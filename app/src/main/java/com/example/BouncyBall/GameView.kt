package com.example.BouncyBall

import android.app.Activity
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

@Composable
fun GameView(
    tilt: Float,
    audioManager: GameAudioManager,
    settingsManager: SettingsManager,
    scoreManager: ScoreManager,
    achievementManager: AchievementManager,
    skinManager: SkinManager
) {
    val context = LocalContext.current
    val activity = context as Activity
    
    val selectedSkin = skinManager.getSelectedSkin()
    val ballColor = selectedSkin.color
    val neonCyan = Color(0xFF00E5FF)
    val neonPink = Color(0xFFFF00E5)
    
    var ball by remember {
        mutableStateOf(Ball(id = 0, position = Offset(200f, 200f), velocity = Offset(0f, 8f)))
    }
    var paddle by remember { mutableStateOf(Paddle(position = Offset(0f, 0f))) }
    var score by remember { mutableIntStateOf(0) }
    var highScore by remember { mutableIntStateOf(scoreManager.getHighScore()) }
    var coinsCollected by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    
    var canvasWidth by remember { mutableFloatStateOf(0f) }
    var canvasHeight by remember { mutableFloatStateOf(0f) }
    val coins = remember { mutableStateListOf<Coin>() }
    val obstacles = remember { mutableStateListOf<Obstacle>() }
    val powerUps = remember { mutableStateListOf<PowerUp>() }
    val particles = remember { mutableStateListOf<Particle>() }
    val haptic = LocalHapticFeedback.current
    
    var difficultyMultiplier by remember { mutableFloatStateOf(1.0f) }
    var lives by remember { mutableIntStateOf(3) }
    var comboCount by remember { mutableIntStateOf(0) }
    var maxCombo by remember { mutableIntStateOf(0) }

    var isSlowMotionActive by remember { mutableStateOf(false) }
    var slowMotionTimer by remember { mutableLongStateOf(0L) }
    val maxSlowMotionTime = 8000L
    
    var isShieldActive by remember { mutableStateOf(false) }
    var isDoublePointsActive by remember { mutableStateOf(false) }
    var doublePointsTimer by remember { mutableLongStateOf(0L) }
    val maxDoublePointsTime = 8000L
    
    var showSkins by remember { mutableStateOf(false) }
    val ballTrail = remember { mutableStateListOf<Offset>() }
    var shakeAmount by remember { mutableFloatStateOf(0f) }

    fun restartGame() {
        ball = Ball(
            id = 0,
            position = Offset(canvasWidth / 2, canvasHeight / 4),
            velocity = Offset(0f, 8f)
        )
        paddle = paddle.copy(position = Offset(canvasWidth / 2 - paddle.width / 2, canvasHeight - 350f))
        score = 0
        coinsCollected = 0
        gameOver = false
        isPaused = false
        coins.clear()
        obstacles.clear()
        powerUps.clear()
        particles.clear()
        ballTrail.clear()
        difficultyMultiplier = 1.0f
        lives = 3
        comboCount = 0
        maxCombo = 0
        isSlowMotionActive = false
        isShieldActive = false
        isDoublePointsActive = false
        slowMotionTimer = 0L
        doublePointsTimer = 0L
        shakeAmount = 0f
        AdHelper.loadRewardedAd(context)
    }

    fun reviveWithReward() {
        lives = 1
        gameOver = false
        isPaused = false
        ball = ball.copy(position = Offset(canvasWidth / 2, canvasHeight / 4), velocity = Offset(0f, 8f))
        ballTrail.clear()
        shakeAmount = 15f
    }

    val backgroundColor by animateColorAsState(
        targetValue = when {
            gameOver -> Color(0xFF0A0014)
            score < 20 -> Color(0xFF0F0C29)
            score < 50 -> Color(0xFF1B1464)
            else -> Color(0xFF000000)
        },
        animationSpec = tween(durationMillis = 2000)
    )

    Box(modifier = Modifier.fillMaxSize().background(backgroundColor).offset(
        (if (shakeAmount > 0) Random.nextFloat() * shakeAmount * (if (Random.nextBoolean()) 1 else -1) else 0f).dp,
        (if (shakeAmount > 0) Random.nextFloat() * shakeAmount * (if (Random.nextBoolean()) 1 else -1) else 0f).dp
    )) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(gameOver, isPaused) {
                    if (gameOver || isPaused) return@pointerInput
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val newPaddleX = (paddle.position.x + dragAmount.x).coerceIn(0f, canvasWidth - paddle.width)
                        paddle = paddle.copy(position = Offset(newPaddleX, paddle.position.y))
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                canvasWidth = size.width
                canvasHeight = size.height

                if (!gameOver) {
                    ballTrail.forEachIndexed { index, offset ->
                        val ratio = index.toFloat() / ballTrail.size
                        val alpha = ratio * 0.6f
                        val color = if (index % 2 == 0) neonCyan else neonPink
                        drawCircle(
                            color = color.copy(alpha = alpha),
                            radius = ball.radius * (0.3f + 0.7f * ratio),
                            center = offset
                        )
                    }

                    drawCircle(
                        color = ballColor.copy(alpha = 0.3f),
                        radius = ball.radius + 15f,
                        center = ball.position
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, ballColor, ballColor.copy(alpha = 0.8f)),
                            center = ball.position,
                            radius = ball.radius
                        ),
                        radius = ball.radius,
                        center = ball.position
                    )
                    
                    if (isShieldActive) {
                        drawCircle(
                            color = neonCyan,
                            radius = ball.radius + 20f,
                            center = ball.position,
                            style = Stroke(width = 6f)
                        )
                    }

                    val paddleRect = Size(paddle.width, paddle.height)
                    drawRoundRect(
                        color = neonCyan.copy(alpha = 0.3f),
                        topLeft = paddle.position - Offset(5f, 5f),
                        size = Size(paddle.width + 10f, paddle.height + 10f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(20f, 20f)
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(neonCyan, neonCyan.copy(alpha = 0.7f))),
                        topLeft = paddle.position,
                        size = paddleRect,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(20f, 20f)
                    )

                    coins.forEach { coin ->
                        drawCircle(color = Color.White, radius = coin.radius + 4f, center = coin.position)
                        drawCircle(color = Color(0xFFFFD700), radius = coin.radius, center = coin.position)
                        drawCircle(color = Color.White.copy(alpha = 0.8f), radius = coin.radius * 0.6f, center = coin.position, style = Stroke(width = 4f))
                    }

                    obstacles.forEach { obstacle ->
                        drawRoundRect(
                            color = Color.Red.copy(alpha = 0.2f),
                            topLeft = obstacle.position - Offset(4f, 4f),
                            size = Size(obstacle.width + 8f, obstacle.height + 8f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(15f, 15f)
                        )
                        drawRoundRect(
                            color = Color.Red,
                            topLeft = obstacle.position,
                            size = Size(obstacle.width, obstacle.height),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(15f, 15f)
                        )
                    }

                    powerUps.forEach { powerUp ->
                        val color = when (powerUp.type) {
                            PowerUpType.SLOW_MOTION -> neonCyan
                            PowerUpType.SHIELD -> Color.Blue
                            PowerUpType.DOUBLE_POINTS -> Color.Yellow
                        }
                        drawCircle(color = color.copy(alpha = 0.4f), radius = powerUp.radius + 10f, center = powerUp.position)
                        drawCircle(color = color, radius = powerUp.radius, center = powerUp.position)
                    }

                    particles.forEach { particle ->
                        drawCircle(color = ballColor.copy(alpha = particle.alpha), radius = particle.radius, center = particle.position)
                    }
                }
            }

            GameHUD(
                score = score, highScore = highScore, coins = coinsCollected, lives = lives, combo = comboCount,
                isSlowMo = isSlowMotionActive, slowMoRatio = slowMotionTimer.toFloat() / maxSlowMotionTime,
                isDoublePoints = isDoublePointsActive, doublePointsRatio = doublePointsTimer.toFloat() / maxDoublePointsTime,
                onPauseToggle = { if (!gameOver) isPaused = !isPaused }
            )

            AnimatedVisibility(visible = isPaused, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut(), modifier = Modifier.align(Alignment.Center)) {
                PauseMenu(onResume = { isPaused = false }, onRestart = { restartGame() })
            }

            AnimatedVisibility(visible = gameOver, enter = slideInVertically { it / 2 } + fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.Center)) {
                GameOverScreen(
                    score = score, 
                    highScore = highScore, 
                    onRestart = { restartGame() }, 
                    onShowSkins = { showSkins = true },
                    onRevive = { AdHelper.showRewardedAd(activity) { reviveWithReward() } },
                    canRevive = AdHelper.isRewardedAdReady()
                )
            }
        }

        if (showSkins) { SkinsDialog(skinManager = skinManager, onClose = { showSkins = false }) }

        Box(modifier = Modifier.align(Alignment.BottomCenter)) {
             AndroidView(
                modifier = Modifier.fillMaxWidth().height(50.dp),
                factory = { context ->
                    AdView(context).apply {
                        setAdSize(AdSize.BANNER)
                        adUnitId = AdHelper.BANNER_AD_UNIT_ID
                        loadAd(AdRequest.Builder().build())
                    }
                }
            )
        }
    }

    LaunchedEffect(gameOver, isPaused, canvasWidth, canvasHeight) {
        if (gameOver || isPaused || canvasWidth == 0f) return@LaunchedEffect

        if (paddle.position.x == 0f) {
             paddle = paddle.copy(position = Offset(canvasWidth / 2 - paddle.width / 2, canvasHeight - 350f))
        }

        var lastTime = System.currentTimeMillis()
        var coinSpawnTimer = 0L
        var obstacleSpawnTimer = 0L
        var powerUpSpawnTimer = 0L

        var currentVx = ball.velocity.x
        var currentVy = ball.velocity.y

        while (true) {
            val currentTime = System.currentTimeMillis()
            val elapsedTime = currentTime - lastTime
            lastTime = currentTime

            val gameSpeed = if (isSlowMotionActive) 0.5f else 1.0f
            delay(16)

            if (shakeAmount > 0) shakeAmount = (shakeAmount - 0.7f).coerceAtLeast(0f)

            val pIterator = particles.iterator()
            while(pIterator.hasNext()) {
                val p = pIterator.next()
                p.alpha -= 0.04f * gameSpeed
                p.radius -= 0.15f * gameSpeed
                if (p.alpha <= 0f || p.radius <= 0f) pIterator.remove()
            }

            coinSpawnTimer += elapsedTime
            obstacleSpawnTimer += elapsedTime
            powerUpSpawnTimer += elapsedTime

            if (isSlowMotionActive) {
                slowMotionTimer -= (elapsedTime / gameSpeed).toLong()
                if (slowMotionTimer <= 0) isSlowMotionActive = false
            }

            if (isDoublePointsActive) {
                doublePointsTimer -= (elapsedTime / gameSpeed).toLong()
                if (doublePointsTimer <= 0) isDoublePointsActive = false
            }

            if (coinSpawnTimer > 3000) {
                coins.add(Coin(id = Random.nextInt(), position = Offset(Random.nextFloat() * (canvasWidth - 120) + 60, Random.nextFloat() * (canvasHeight / 2) + 100)))
                coinSpawnTimer = 0
            }

            if (score > 10 && obstacleSpawnTimer > 5000) {
                obstacles.add(Obstacle(position = Offset(Random.nextFloat() * (canvasWidth - 200), Random.nextFloat() * (canvasHeight / 3) + 200), velocity = Offset(if (Random.nextBoolean()) 5f else -5f, 0f)))
                obstacleSpawnTimer = 0
            }

            if (powerUpSpawnTimer > 15000) {
                powerUps.add(PowerUp(type = PowerUpType.entries.random(), position = Offset(Random.nextFloat() * (canvasWidth - 100) + 50, Random.nextFloat() * (canvasHeight / 2) + 150)))
                powerUpSpawnTimer = 0
            }

            difficultyMultiplier = 1.0f + (score / 40.0f)
            val gravity = 0.65f * difficultyMultiplier
            
            val tiltAccel = tilt * -0.5f 
            currentVx = (currentVx + tiltAccel * gameSpeed).coerceIn(-28f, 28f)
            currentVy += gravity * gameSpeed
            
            currentVx *= 0.995f

            var nx = ball.position.x + currentVx * gameSpeed
            var ny = ball.position.y + currentVy * gameSpeed

            ballTrail.add(ball.position)
            if (ballTrail.size > 15) ballTrail.removeAt(0)

            if (nx < ball.radius) {
                nx = ball.radius
                currentVx = abs(currentVx) * 0.95f + 5f 
                audioManager.playBounceSound(currentVy, nx, canvasWidth)
                shakeAmount = 8f
                repeat(10) { particles.add(Particle(Offset(nx, ny), Random.nextFloat() * 8 + 2, 1f)) }
            } else if (nx > canvasWidth - ball.radius) {
                nx = canvasWidth - ball.radius
                currentVx = -(abs(currentVx) * 0.95f + 5f)
                audioManager.playBounceSound(currentVy, nx, canvasWidth)
                shakeAmount = 8f
                repeat(10) { particles.add(Particle(Offset(nx, ny), Random.nextFloat() * 8 + 2, 1f)) }
            }

            if (ny < ball.radius) {
                ny = ball.radius
                currentVy = abs(currentVy) * 0.85f
                audioManager.playBounceSound(currentVy, nx, canvasWidth)
            }

            if (ny + ball.radius > paddle.position.y && ball.position.y + ball.radius <= paddle.position.y &&
                nx > paddle.position.x - 10f && nx < paddle.position.x + paddle.width + 10f) {
                
                val centerPaddle = paddle.position.x + paddle.width / 2
                val hitPoint = (nx - centerPaddle) / (paddle.width / 2) 
                
                currentVx = (currentVx * 0.25f + hitPoint * 32f).coerceIn(-32f, 32f)
                currentVy = -abs(currentVy) * 1.18f
                ny = paddle.position.y - ball.radius
                
                if (abs(currentVx) < 6f) { currentVx = if (hitPoint >= 0) 8f else -8f }

                score += if (isDoublePointsActive) 2 else 1
                comboCount++
                if (comboCount > maxCombo) maxCombo = comboCount
                audioManager.playBounceSound(currentVy, nx, canvasWidth)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                shakeAmount = 12f
                repeat(25) { particles.add(Particle(Offset(nx, ny), Random.nextFloat() * 12 + 4, 1f)) }
            }

            if (ny > canvasHeight + ball.radius * 3) {
                if (isShieldActive) {
                    isShieldActive = false
                    currentVy = -abs(currentVy) * 0.9f
                    ny = paddle.position.y - ball.radius
                    shakeAmount = 15f
                } else {
                    lives--
                    comboCount = 0
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (lives <= 0) {
                        gameOver = true
                        scoreManager.saveHighScore(score)
                        achievementManager.checkAchievements(score, maxCombo)
                        achievementManager.checkCoinAchievement(coinsCollected)
                        skinManager.unlockSkins(score)
                        audioManager.playGameOverSound()
                        break
                    } else {
                        nx = canvasWidth / 2
                        ny = canvasHeight / 4
                        currentVx = if (Random.nextBoolean()) 10f else -10f
                        currentVy = 10f
                        ballTrail.clear()
                        shakeAmount = 20f
                    }
                }
            }

            obstacles.forEachIndexed { index, obs ->
                val nextPos = obs.position + obs.velocity * gameSpeed
                var nextVel = obs.velocity
                if (nextPos.x < 0 || nextPos.x > canvasWidth - obs.width) nextVel = nextVel.copy(x = -nextVel.x)
                obstacles[index] = obs.copy(position = nextPos, velocity = nextVel)
                
                if (nx + ball.radius > obs.position.x && nx - ball.radius < obs.position.x + obs.width &&
                    ny + ball.radius > obs.position.y && ny - ball.radius < obs.position.y + obs.height) {
                    
                    val hitFromLeft = ball.position.x < obs.position.x
                    val hitFromRight = ball.position.x > obs.position.x + obs.width
                    
                    if (hitFromLeft || hitFromRight) {
                        currentVx = -currentVx * 1.15f
                        nx = if (hitFromLeft) obs.position.x - ball.radius else obs.position.x + obs.width + ball.radius
                    } else {
                        currentVy = -currentVy * 1.15f
                        ny = if (ball.position.y < obs.position.y) obs.position.y - ball.radius else obs.position.y + obs.height + ball.radius
                    }
                    
                    audioManager.playBounceSound(currentVy, nx, canvasWidth)
                    shakeAmount = 10f
                    comboCount = 0
                    repeat(15) { particles.add(Particle(Offset(nx, ny), Random.nextFloat() * 8 + 3, 1f)) }
                }
            }

            val coinCollided = coins.find { sqrt((nx - it.position.x).pow(2) + (ny - it.position.y).pow(2)) < ball.radius + it.radius }
            if (coinCollided != null) {
                coins.remove(coinCollided)
                coinsCollected++
                audioManager.playCoinCollectionSound()
                repeat(15) { particles.add(Particle(coinCollided.position, Random.nextFloat() * 10 + 5, 1f)) }
            }

            val puCollided = powerUps.find { sqrt((nx - it.position.x).pow(2) + (ny - it.position.y).pow(2)) < ball.radius + it.radius }
            if (puCollided != null) {
                powerUps.remove(puCollided)
                when(puCollided.type) {
                    PowerUpType.SLOW_MOTION -> { isSlowMotionActive = true; slowMotionTimer = maxSlowMotionTime }
                    PowerUpType.SHIELD -> { isShieldActive = true }
                    PowerUpType.DOUBLE_POINTS -> { isDoublePointsActive = true; doublePointsTimer = maxDoublePointsTime }
                }
                audioManager.playCoinCollectionSound()
                repeat(20) { particles.add(Particle(puCollided.position, Random.nextFloat() * 12 + 6, 1f)) }
            }

            ball = ball.copy(position = Offset(nx, ny), velocity = Offset(currentVx, currentVy))
        }
    }
}

@Composable
fun GameHUD(
    score: Int, highScore: Int, coins: Int, lives: Int, combo: Int,
    isSlowMo: Boolean, slowMoRatio: Float, isDoublePoints: Boolean, doublePointsRatio: Float,
    onPauseToggle: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().padding(16.dp).statusBarsPadding()) {
        Column {
            Text(text = "SCORE", style = MaterialTheme.typography.labelSmall, color = Color.Cyan.copy(alpha = 0.8f))
            Text(
                text = "$score",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Black,
                    shadow = Shadow(color = Color.Black, blurRadius = 15f)
                ),
                color = Color.White
            )
            Text(text = "BEST: $highScore", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
        }

        Column(modifier = Modifier.align(Alignment.TopEnd), horizontalAlignment = Alignment.End) {
            IconButton(onClick = onPauseToggle, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.Pause, "Pause", tint = Color.Cyan, modifier = Modifier.size(40.dp))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row {
                repeat(3) { index ->
                    Icon(
                        imageVector = Icons.Default.Favorite, contentDescription = null,
                        tint = if (index < lives) Color.Red else Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.size(30.dp).padding(horizontal = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.MonetizationOn, null, tint = Color(0xFFFFD700), modifier = Modifier.size(26.dp))
                Text(" $coins", color = Color.White, fontWeight = FontWeight.Black, fontSize = 22.sp)
            }
        }

        if (combo > 1) {
            Box(modifier = Modifier.align(Alignment.Center).offset(y = (-150).dp)) {
                Text(
                    text = "${combo}x COMBO!",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Black, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    ),
                    color = Color.Yellow
                )
            }
        }

        Column(modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 80.dp)) {
            if (isSlowMo) PowerUpIndicator("Slow Motion", Color.Cyan, slowMoRatio)
            if (isDoublePoints) PowerUpIndicator("2x Points", Color.Yellow, doublePointsRatio)
        }
    }
}

@Composable
fun PowerUpIndicator(text: String, color: Color, ratio: Float) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Surface(
            color = color.copy(alpha = 0.2f),
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(2.dp, color)
        ) {
            Text(
                text = text, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold
            )
        }
        LinearProgressIndicator(
            progress = { ratio },
            modifier = Modifier.width(110.dp).height(6.dp).padding(top = 4.dp).clip(CircleShape),
            color = color, trackColor = Color.White.copy(alpha = 0.1f),
        )
    }
}

@Composable
fun PauseMenu(onResume: () -> Unit, onRestart: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1464).copy(alpha = 0.95f)),
        shape = RoundedCornerShape(32.dp),
        modifier = Modifier.width(320.dp).shadow(40.dp, RoundedCornerShape(32.dp), ambientColor = Color.Cyan, spotColor = Color.Cyan)
    ) {
        Column(modifier = Modifier.padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("PAUSED", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black, color = Color.White)
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onResume, 
                modifier = Modifier.fillMaxWidth().height(60.dp), 
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
            ) {
                Icon(Icons.Default.PlayArrow, null, tint = Color.Black)
                Spacer(Modifier.width(12.dp))
                Text("RESUME", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            }
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(
                onClick = onRestart, 
                modifier = Modifier.fillMaxWidth().height(60.dp), 
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(2.dp, Color.White.copy(alpha = 0.5f))
            ) {
                Icon(Icons.Default.Refresh, null, tint = Color.White)
                Spacer(Modifier.width(12.dp))
                Text("RESTART", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
fun GameOverScreen(
    score: Int, 
    highScore: Int, 
    onRestart: () -> Unit, 
    onShowSkins: () -> Unit,
    onRevive: () -> Unit,
    canRevive: Boolean
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2D0000).copy(alpha = 0.95f)),
        shape = RoundedCornerShape(32.dp),
        modifier = Modifier.width(340.dp).shadow(40.dp, RoundedCornerShape(32.dp), ambientColor = Color.Red, spotColor = Color.Red)
    ) {
        Column(modifier = Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("GAME OVER", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black, color = Color.White)
            Spacer(modifier = Modifier.height(24.dp))
            Text("Score: $score", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
            if (score >= highScore && score > 0) {
                Text("NEW HIGH SCORE!", color = Color.Yellow, fontWeight = FontWeight.Black, fontSize = 22.sp, modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(modifier = Modifier.height(32.dp))
            
            if (canRevive) {
                Button(
                    onClick = onRevive, 
                    modifier = Modifier.fillMaxWidth().height(64.dp), 
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) {
                    Icon(Icons.Default.PlayCircle, null, tint = Color.White)
                    Spacer(Modifier.width(10.dp))
                    Text("REVIVE (AD)", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Button(
                onClick = onRestart, modifier = Modifier.fillMaxWidth().height(60.dp), 
                shape = RoundedCornerShape(20.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.White)
            ) {
                Text("PLAY AGAIN", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.Black)
            }
            Spacer(modifier = Modifier.height(16.dp))
            TextButton(onClick = onShowSkins) {
                Icon(Icons.Default.Palette, null, tint = Color.Cyan)
                Spacer(Modifier.width(8.dp))
                Text("CHANGE SKIN", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.Cyan)
            }
        }
    }
}

@Composable
fun SkinsDialog(skinManager: SkinManager, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("CLOSE", fontWeight = FontWeight.Bold, color = Color.Cyan) } },
        title = { Text("UNLOCKED SKINS", fontWeight = FontWeight.Black, color = Color.White) },
        containerColor = Color(0xFF0F0C29),
        text = {
            val unlocked = skinManager.getUnlockedSkins()
            Column {
                unlocked.forEach { skin ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .clickable { skinManager.setSelectedSkin(skin.name); onClose() }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(skin.color).shadow(10.dp, CircleShape, spotColor = skin.color))
                        Spacer(Modifier.width(20.dp))
                        Text(skin.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                        if (skinManager.getSelectedSkin().name == skin.name) {
                            Spacer(Modifier.weight(1f))
                            Icon(Icons.Default.CheckCircle, null, tint = Color.Cyan, modifier = Modifier.size(32.dp))
                        }
                    }
                }
            }
        },
        shape = RoundedCornerShape(28.dp)
    )
}
