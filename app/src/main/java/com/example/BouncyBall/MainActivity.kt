package com.example.BouncyBall

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.example.BouncyBall.ui.theme.BouncyBallTheme

class MainActivity : ComponentActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var tilt by mutableFloatStateOf(0f)
    private lateinit var audioManager: GameAudioManager
    private lateinit var settingsManager: SettingsManager
    private lateinit var scoreManager: ScoreManager
    private lateinit var achievementManager: AchievementManager
    private lateinit var skinManager: SkinManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        AdHelper.initialize(this)
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        audioManager = GameAudioManager(this)
        settingsManager = SettingsManager(this)
        scoreManager = ScoreManager(this)
        achievementManager = AchievementManager(this)
        skinManager = SkinManager(this)

        setContent {
            val isDarkTheme by remember { settingsManager.isDarkTheme }
            BouncyBallTheme(darkTheme = isDarkTheme) {
                GameView(
                    tilt = tilt,
                    audioManager = audioManager,
                    settingsManager = settingsManager,
                    scoreManager = scoreManager,
                    achievementManager = achievementManager,
                    skinManager = skinManager
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        audioManager.release()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed for this implementation
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            tilt = event.values[0]
        }
    }
}
