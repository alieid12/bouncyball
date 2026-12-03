package com.example.BouncyBall

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlin.math.abs

class GameAudioManager(private val context: Context) {

    private val soundPool: SoundPool
    private var bounceSoundId: Int = 0
    private var coinCollectionSoundId: Int = 0
    private var gameOverSoundId: Int = 0

    init {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(3) // Increased max streams to 3
            .setAudioAttributes(audioAttributes)
            .build()

        // Load the sounds from the raw resource files.
        bounceSoundId = loadSound("bounce")
        coinCollectionSoundId = loadSound("coin_collection")
        gameOverSoundId = loadSound("game_over")
    }

    private fun loadSound(soundName: String): Int {
        val soundId = context.resources.getIdentifier(soundName, "raw", context.packageName)
        return if (soundId != 0) {
            soundPool.load(context, soundId, 1)
        } else {
            0
        }
    }

    fun playBounceSound(velocity: Float, xPosition: Float, screenWidth: Float) {
        if (bounceSoundId == 0) return

        // Pitch is proportional to the bounce intensity (vertical velocity)
        val rate = (1.0f + abs(velocity) / 30f).coerceIn(0.5f, 2.0f)
        val (leftVolume, rightVolume) = calculateStereoPan(xPosition, screenWidth)

        soundPool.play(bounceSoundId, leftVolume, rightVolume, 1, 0, rate)
    }

    fun playCoinCollectionSound() {
        if (coinCollectionSoundId == 0) return
        soundPool.play(coinCollectionSoundId, 1f, 1f, 1, 0, 1f)
    }

    fun playGameOverSound() {
        if (gameOverSoundId == 0) return
        soundPool.play(gameOverSoundId, 1f, 1f, 1, 0, 1f)
    }

    private fun calculateStereoPan(xPosition: Float, screenWidth: Float): Pair<Float, Float> {
        if (screenWidth == 0f) {
            return Pair(1f, 1f)
        }
        val pan = (xPosition / screenWidth).coerceIn(0f, 1f) // 0 (left) to 1 (right)
        val leftVolume = 1.0f - pan
        val rightVolume = pan
        return Pair(leftVolume, rightVolume)
    }

    fun release() {
        soundPool.release()
    }
}
