package com.example.bullynggame.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val GALAGA_WORLD_WIDTH = 360f
private const val GALAGA_WORLD_HEIGHT = 640f
private const val GALAGA_TARGET_WAVES = 5
private const val GALAGA_PLAYER_Y = 586f
private const val GALAGA_PLAYER_SPEED = 270f
private const val GALAGA_PLAYER_RADIUS = 18f
private const val GALAGA_ENEMY_RADIUS = 16f
private const val GALAGA_SHOOT_INTERVAL = 0.19f
private const val GALAGA_BOMB_RADIUS = 46f
private const val GALAGA_BOSS_MAX_HP = 58

private enum class GalagaStatus {
    PLAYING,
    FAILED,
    COMPLETED
}

private data class GalagaEnemy(
    val id: Int,
    val x: Float,
    val y: Float,
    val formationX: Float,
    val formationY: Float,
    val row: Int,
    val type: Int,
    val hp: Int,
    val diving: Boolean,
    val diveProgress: Float,
    val nextDiveAt: Float,
    val nextFireAt: Float,
    val nextBombAt: Float
)

private data class GalagaBullet(
    val id: Int,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float
)

private data class GalagaBomb(
    val id: Int,
    val x: Float,
    val y: Float,
    val vy: Float,
    val exploding: Boolean,
    val explosionTimer: Float,
    val damageApplied: Boolean
)

private data class GalagaBoss(
    val x: Float,
    val y: Float,
    val hp: Int,
    val maxHp: Int,
    val nextFireAt: Float,
    val nextBombAt: Float
)

private data class GalagaStar(
    val x: Float,
    val y: Float,
    val speed: Float,
    val size: Float
)

@Composable
fun GalagaLevelScreen(
    onLevelCompleted: () -> Unit
) {
    var playerX by remember { mutableFloatStateOf(GALAGA_WORLD_WIDTH / 2f) }
    var score by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }
    var wave by remember { mutableIntStateOf(0) }
    var gameTime by remember { mutableFloatStateOf(0f) }
    var shootCooldown by remember { mutableFloatStateOf(0f) }
    var enemyShotCooldown by remember { mutableFloatStateOf(0f) }
    var enemyBombCooldown by remember { mutableFloatStateOf(0f) }
    var invincibleTimer by remember { mutableFloatStateOf(0f) }
    var status by remember { mutableStateOf(GalagaStatus.PLAYING) }
    var leftPressed by remember { mutableStateOf(false) }
    var rightPressed by remember { mutableStateOf(false) }
    var nextEnemyId by remember { mutableIntStateOf(1) }
    var nextBulletId by remember { mutableIntStateOf(1) }
    var nextBombId by remember { mutableIntStateOf(1) }
    var boss by remember { mutableStateOf<GalagaBoss?>(null) }

    val enemies = remember { mutableStateListOf<GalagaEnemy>() }
    val playerBullets = remember { mutableStateListOf<GalagaBullet>() }
    val enemyBullets = remember { mutableStateListOf<GalagaBullet>() }
    val bombs = remember { mutableStateListOf<GalagaBomb>() }
    val stars = remember {
        List(58) {
            GalagaStar(
                x = Random.nextFloat() * GALAGA_WORLD_WIDTH,
                y = Random.nextFloat() * GALAGA_WORLD_HEIGHT,
                speed = 16f + Random.nextFloat() * 52f,
                size = 1.1f + Random.nextFloat() * 2.4f
            )
        }
    }

    fun stopInput() {
        leftPressed = false
        rightPressed = false
    }

    fun spawnWave(nextWave: Int) {
        enemies.clear()
        playerBullets.clear()
        enemyBullets.clear()
        bombs.clear()
        shootCooldown = 0.15f
        enemyShotCooldown = 0.9f
        enemyBombCooldown = 1.4f
        invincibleTimer = 0.7f
        wave = nextWave

        if (nextWave >= 5) {
            boss = GalagaBoss(
                x = GALAGA_WORLD_WIDTH / 2f,
                y = 92f,
                hp = GALAGA_BOSS_MAX_HP,
                maxHp = GALAGA_BOSS_MAX_HP,
                nextFireAt = gameTime + 1.1f,
                nextBombAt = gameTime + 1.8f
            )
            return
        }

        boss = null

        val columns = if (nextWave == 1) 5 else 6
        val rows = if (nextWave <= 2) 2 else 3
        val gapX = 48f
        val gapY = 42f
        val startX = (GALAGA_WORLD_WIDTH - gapX * (columns - 1)) / 2f
        val startY = 74f

        repeat(rows) { row ->
            repeat(columns) { column ->
                val type = when (row) {
                    0 -> if (nextWave >= 3) 2 else 1
                    1 -> if (nextWave >= 3) 1 else 0
                    else -> 0
                }
                val hp = when {
                    nextWave >= 3 && type == 2 -> 3
                    nextWave >= 3 && type == 1 -> 2
                    else -> 1
                }
                val formationX = startX + column * gapX
                val formationY = startY + row * gapY
                enemies.add(
                    GalagaEnemy(
                        id = nextEnemyId++,
                        x = formationX,
                        y = formationY - 170f - row * 22f,
                        formationX = formationX,
                        formationY = formationY,
                        row = row,
                        type = type,
                        hp = hp,
                        diving = false,
                        diveProgress = 0f,
                        nextDiveAt = gameTime + 5.0f + row * 1.15f + column * 0.55f,
                        nextFireAt = if (nextWave >= 2) {
                            gameTime + 2.2f + Random.nextFloat() * 3.6f + row * 0.55f + column * 0.18f
                        } else {
                            Float.POSITIVE_INFINITY
                        },
                        nextBombAt = if (nextWave >= 4) {
                            gameTime + 2.2f + Random.nextFloat() * 2.8f + column * 0.18f
                        } else {
                            Float.POSITIVE_INFINITY
                        }
                    )
                )
            }
        }
    }

    fun resetGame() {
        playerX = GALAGA_WORLD_WIDTH / 2f
        score = 0
        lives = 3
        gameTime = 0f
        nextEnemyId = 1
        nextBulletId = 1
        nextBombId = 1
        enemyShotCooldown = 0f
        enemyBombCooldown = 0f
        boss = null
        status = GalagaStatus.PLAYING
        stopInput()
        spawnWave(1)
    }

    fun addPlayerBullet() {
        if (playerBullets.size >= 4) {
            return
        }

        playerBullets.add(
            GalagaBullet(
                id = nextBulletId++,
                x = playerX,
                y = GALAGA_PLAYER_Y - 34f,
                vx = 0f,
                vy = -470f
            )
        )
    }

    fun damagePlayer() {
        if (invincibleTimer > 0f || status != GalagaStatus.PLAYING) {
            return
        }

        lives -= 1
        invincibleTimer = 1.25f
        enemyBullets.clear()

        if (lives <= 0) {
            status = GalagaStatus.FAILED
            stopInput()
        }
    }

    fun simulateStep(dt: Float) {
        if (status != GalagaStatus.PLAYING) {
            return
        }

        if (wave == 0 || enemies.isEmpty() && gameTime <= 0f) {
            spawnWave(1)
            return
        }

        gameTime += dt
        shootCooldown = (shootCooldown - dt).coerceAtLeast(0f)
        enemyShotCooldown = (enemyShotCooldown - dt).coerceAtLeast(0f)
        enemyBombCooldown = (enemyBombCooldown - dt).coerceAtLeast(0f)
        invincibleTimer = (invincibleTimer - dt).coerceAtLeast(0f)

        val moveDirection = when {
            leftPressed && !rightPressed -> -1f
            rightPressed && !leftPressed -> 1f
            else -> 0f
        }

        playerX = (playerX + moveDirection * GALAGA_PLAYER_SPEED * dt)
            .coerceIn(28f, GALAGA_WORLD_WIDTH - 28f)

        if (shootCooldown <= 0f) {
            addPlayerBullet()
            shootCooldown = GALAGA_SHOOT_INTERVAL
        }

        for (index in playerBullets.indices.reversed()) {
            val bullet = playerBullets[index]
            val updated = bullet.copy(
                x = bullet.x + bullet.vx * dt,
                y = bullet.y + bullet.vy * dt
            )

            if (updated.y < -20f) {
                playerBullets.removeAt(index)
            } else {
                playerBullets[index] = updated
            }
        }

        for (index in enemyBullets.indices.reversed()) {
            val bullet = enemyBullets[index]
            val updated = bullet.copy(
                x = bullet.x + bullet.vx * dt,
                y = bullet.y + bullet.vy * dt
            )

            if (updated.y > GALAGA_WORLD_HEIGHT + 20f || updated.x < -20f || updated.x > GALAGA_WORLD_WIDTH + 20f) {
                enemyBullets.removeAt(index)
            } else {
                enemyBullets[index] = updated
            }
        }

        for (index in enemies.indices.reversed()) {
            val enemy = enemies[index]
            val formationX = enemy.formationX + sin(gameTime * 1.65f + enemy.row * 0.75f) * 18f
            val formationY = enemy.formationY + cos(gameTime * 1.15f + enemy.id * 0.2f) * 5f
            var updatedEnemy = enemy

            if (enemy.diving) {
                val progress = (enemy.diveProgress + dt * (0.075f + wave * 0.008f)).coerceAtMost(1.08f)
                val curve = sin(progress * PI.toFloat() * 2f + enemy.id * 0.41f)
                val diveX = enemy.formationX + curve * (74f + enemy.type * 12f)
                val diveY = enemy.formationY + progress * 555f

                updatedEnemy = if (progress >= 1f) {
                    enemy.copy(
                        x = formationX,
                        y = formationY,
                        diving = false,
                        diveProgress = 0f,
                        nextDiveAt = gameTime + 5.0f + Random.nextFloat() * 3.5f
                    )
                } else {
                    enemy.copy(
                        x = diveX.coerceIn(18f, GALAGA_WORLD_WIDTH - 18f),
                        y = diveY,
                        diveProgress = progress
                    )
                }
            } else {
                val enterSpeed = 38f + wave * 4f
                val nextY = if (enemy.y < formationY) {
                    (enemy.y + enterSpeed * dt).coerceAtMost(formationY)
                } else {
                    formationY
                }

                updatedEnemy = enemy.copy(
                    x = formationX,
                    y = nextY,
                    diving = gameTime >= enemy.nextDiveAt && enemy.y >= enemy.formationY - 2f
                )
            }

            if (updatedEnemy.y > GALAGA_WORLD_HEIGHT + 38f) {
                updatedEnemy = updatedEnemy.copy(
                    x = formationX,
                    y = formationY,
                    diving = false,
                    diveProgress = 0f,
                    nextDiveAt = gameTime + 4.8f + Random.nextFloat() * 3.2f
                )
            }

            if (wave >= 2 &&
                gameTime >= updatedEnemy.nextFireAt &&
                enemyShotCooldown <= 0f &&
                updatedEnemy.y > 36f &&
                enemyBullets.size < 3 + wave
            ) {
                val dx = (playerX - updatedEnemy.x).coerceIn(-130f, 130f)
                val aim = dx / 160f
                enemyBullets.add(
                    GalagaBullet(
                        id = nextBulletId++,
                        x = updatedEnemy.x,
                        y = updatedEnemy.y + 16f,
                        vx = aim * 94f,
                        vy = 150f + wave * 16f
                    )
                )
                enemyShotCooldown = when (wave) {
                    2 -> 0.82f
                    3 -> 0.68f
                    else -> 0.58f
                }
                updatedEnemy = updatedEnemy.copy(
                    nextFireAt = gameTime + 2.0f + Random.nextFloat() * 2.7f
                )
            }

            if (wave >= 4 &&
                gameTime >= updatedEnemy.nextBombAt &&
                enemyBombCooldown <= 0f &&
                updatedEnemy.y > 42f &&
                bombs.size < 3
            ) {
                bombs.add(
                    GalagaBomb(
                        id = nextBombId++,
                        x = updatedEnemy.x,
                        y = updatedEnemy.y + 18f,
                        vy = 92f,
                        exploding = false,
                        explosionTimer = 0f,
                        damageApplied = false
                    )
                )
                enemyBombCooldown = 1.6f
                updatedEnemy = updatedEnemy.copy(
                    nextBombAt = gameTime + 4.0f + Random.nextFloat() * 3.2f
                )
            }

            enemies[index] = updatedEnemy
        }

        boss?.let { currentBoss ->
            var updatedBoss = currentBoss.copy(
                x = GALAGA_WORLD_WIDTH / 2f + sin(gameTime * 0.72f) * 94f,
                y = 86f + cos(gameTime * 0.86f) * 12f
            )

            if (gameTime >= updatedBoss.nextFireAt && enemyBullets.size < 8) {
                val dx = (playerX - updatedBoss.x).coerceIn(-160f, 160f)
                val aim = dx / 190f
                listOf(-0.42f, 0f, 0.42f).forEach { spread ->
                    enemyBullets.add(
                        GalagaBullet(
                            id = nextBulletId++,
                            x = updatedBoss.x,
                            y = updatedBoss.y + 34f,
                            vx = (aim + spread) * 104f,
                            vy = 176f
                        )
                    )
                }
                updatedBoss = updatedBoss.copy(
                    nextFireAt = gameTime + 0.95f
                )
            }

            if (gameTime >= updatedBoss.nextBombAt && bombs.size < 4) {
                bombs.add(
                    GalagaBomb(
                        id = nextBombId++,
                        x = updatedBoss.x + Random.nextFloat() * 78f - 39f,
                        y = updatedBoss.y + 44f,
                        vy = 96f,
                        exploding = false,
                        explosionTimer = 0f,
                        damageApplied = false
                    )
                )
                updatedBoss = updatedBoss.copy(
                    nextBombAt = gameTime + 1.85f + Random.nextFloat() * 0.9f
                )
            }

            boss = updatedBoss
        }

        var playerHitByBomb = false
        for (bombIndex in bombs.indices.reversed()) {
            if (bombIndex >= bombs.size) {
                continue
            }

            val bomb = bombs[bombIndex]
            var updatedBomb = if (bomb.exploding) {
                bomb.copy(explosionTimer = bomb.explosionTimer - dt)
            } else {
                val nextY = bomb.y + bomb.vy * dt

                if (nextY >= GALAGA_PLAYER_Y + 2f || nextY > GALAGA_WORLD_HEIGHT - 36f) {
                    bomb.copy(
                        y = nextY,
                        exploding = true,
                        explosionTimer = 0.42f,
                        damageApplied = false
                    )
                } else {
                    bomb.copy(y = nextY)
                }
            }

            if (updatedBomb.explosionTimer <= 0f && updatedBomb.exploding) {
                bombs.removeAt(bombIndex)
                continue
            }

            if (updatedBomb.exploding &&
                !updatedBomb.damageApplied &&
                distanceSquared(updatedBomb.x, updatedBomb.y, playerX, GALAGA_PLAYER_Y) <= GALAGA_BOMB_RADIUS * GALAGA_BOMB_RADIUS
            ) {
                updatedBomb = updatedBomb.copy(damageApplied = true)
                playerHitByBomb = true
            }

            bombs[bombIndex] = updatedBomb
        }

        if (playerHitByBomb) {
            damagePlayer()
            if (status != GalagaStatus.PLAYING) {
                return
            }
        }

        for (bulletIndex in playerBullets.indices.reversed()) {
            if (bulletIndex >= playerBullets.size) {
                continue
            }

            val bullet = playerBullets[bulletIndex]
            var hitEnemyIndex = -1

            for (enemyIndex in enemies.indices) {
                val enemy = enemies[enemyIndex]
                if (distanceSquared(bullet.x, bullet.y, enemy.x, enemy.y) <= GALAGA_ENEMY_RADIUS * GALAGA_ENEMY_RADIUS) {
                    hitEnemyIndex = enemyIndex
                    break
                }
            }

            if (hitEnemyIndex >= 0) {
                playerBullets.removeAt(bulletIndex)
                val enemy = enemies[hitEnemyIndex]
                val nextHp = enemy.hp - 1

                if (nextHp <= 0) {
                    score += 100 + enemy.type * 50
                    enemies.removeAt(hitEnemyIndex)
                } else {
                    score += 40
                    enemies[hitEnemyIndex] = enemy.copy(hp = nextHp)
                }
            } else {
                val currentBoss = boss
                if (currentBoss != null &&
                    absWithin(bullet.x, currentBoss.x, 50f) &&
                    absWithin(bullet.y, currentBoss.y, 38f)
                ) {
                    playerBullets.removeAt(bulletIndex)
                    val nextHp = currentBoss.hp - 1
                    score += 35
                    boss = if (nextHp <= 0) {
                        score += 850
                        null
                    } else {
                        currentBoss.copy(hp = nextHp)
                    }
                }
            }
        }

        var playerHitByBullet = false
        for (bulletIndex in enemyBullets.indices.reversed()) {
            if (bulletIndex >= enemyBullets.size) {
                continue
            }

            val bullet = enemyBullets[bulletIndex]

            if (distanceSquared(bullet.x, bullet.y, playerX, GALAGA_PLAYER_Y) <= GALAGA_PLAYER_RADIUS * GALAGA_PLAYER_RADIUS) {
                enemyBullets.removeAt(bulletIndex)
                playerHitByBullet = true
                break
            }
        }

        if (playerHitByBullet) {
            damagePlayer()
            if (status != GalagaStatus.PLAYING) {
                return
            }
        }

        var playerHitByEnemy = false
        for (enemyIndex in enemies.indices.reversed()) {
            if (enemyIndex >= enemies.size) {
                continue
            }

            val enemy = enemies[enemyIndex]

            if (distanceSquared(enemy.x, enemy.y, playerX, GALAGA_PLAYER_Y) <= 28f * 28f) {
                enemies.removeAt(enemyIndex)
                playerHitByEnemy = true
                break
            }
        }

        if (playerHitByEnemy) {
            damagePlayer()
            if (status != GalagaStatus.PLAYING) {
                return
            }
        }

        if (wave >= GALAGA_TARGET_WAVES) {
            if (boss == null) {
                status = GalagaStatus.COMPLETED
                stopInput()
            }
        } else if (enemies.isEmpty()) {
            spawnWave(wave + 1)
        }
    }

    LaunchedEffect(status) {
        if (status != GalagaStatus.PLAYING) {
            return@LaunchedEffect
        }

        var lastFrameTime = withFrameNanos { it }
        var accumulator = 0f

        while (status == GalagaStatus.PLAYING) {
            val frameTime = withFrameNanos { it }
            accumulator += ((frameTime - lastFrameTime) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastFrameTime = frameTime

            var steps = 0
            while (accumulator >= 1f / 60f && steps < 4 && status == GalagaStatus.PLAYING) {
                simulateStep(1f / 60f)
                accumulator -= 1f / 60f
                steps += 1
            }

            if (steps >= 4) {
                accumulator = 0f
            }
        }
    }

    val displayedWave = wave.coerceAtLeast(1)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060814))
    ) {
        val isLandscape = maxWidth > maxHeight
        val isTablet = minOf(maxWidth, maxHeight) >= 600.dp
        val topPadding = if (isLandscape) 12.dp else 58.dp
        val statsFontSize = if (isLandscape) 16.sp else 18.sp
        val controlHeight = if (isLandscape) 52.dp else 68.dp
        val verticalGap = if (isLandscape) 8.dp else 10.dp
        val contentMaxWidth = when {
            isLandscape && isTablet -> 1100.dp
            isLandscape -> 780.dp
            else -> 620.dp
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = contentMaxWidth)
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(start = 12.dp, top = topPadding, end = 12.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Очки: $score",
                color = Color(0xFFE8F6FF),
                fontSize = statsFontSize,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Волна: $displayedWave/$GALAGA_TARGET_WAVES",
                color = Color(0xFFFFC107),
                fontSize = statsFontSize,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Жизни: $lives",
                color = if (lives <= 1) Color(0xFFE53935) else Color(0xFF8BE9FD),
                fontSize = statsFontSize,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(verticalGap))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color(0xFF050711), RoundedCornerShape(6.dp))
                .border(1.dp, Color(0xFF243B66), RoundedCornerShape(6.dp))
                .pointerInput(status) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressedPointer = event.changes.firstOrNull { it.pressed }

                            if (pressedPointer != null && status == GalagaStatus.PLAYING && size.width > 0) {
                                val worldX = pressedPointer.position.x / size.width * GALAGA_WORLD_WIDTH
                                playerX = worldX.coerceIn(28f, GALAGA_WORLD_WIDTH - 28f)
                            }
                        }
                    }
                }
        ) {
            drawGalagaScene(
                playerX = playerX,
                enemies = enemies,
                playerBullets = playerBullets,
                enemyBullets = enemyBullets,
                bombs = bombs,
                boss = boss,
                stars = stars,
                gameTime = gameTime,
                invincibleTimer = invincibleTimer,
                status = status
            )
        }

        Spacer(modifier = Modifier.height(verticalGap))

        when (status) {
            GalagaStatus.PLAYING -> {
                GalagaControls(
                    canPlay = true,
                    leftPressed = leftPressed,
                    rightPressed = rightPressed,
                    onLeftPressedChange = { leftPressed = it },
                    onRightPressedChange = { rightPressed = it },
                    buttonHeight = controlHeight
                )
            }

            GalagaStatus.FAILED -> {
                Text(
                    text = "Корабль сбит.",
                    color = Color(0xFFE53935),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = { resetGame() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE53935),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Заново",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            GalagaStatus.COMPLETED -> {
                Text(
                    text = "Волны отбиты.",
                    color = Color(0xFF4CAF50),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onLevelCompleted,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4CAF50),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Дальше",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun GalagaControls(
    canPlay: Boolean,
    leftPressed: Boolean,
    rightPressed: Boolean,
    onLeftPressedChange: (Boolean) -> Unit,
    onRightPressedChange: (Boolean) -> Unit,
    buttonHeight: Dp = 68.dp
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GalagaHoldButton(
            text = "←",
            enabled = canPlay,
            isPressed = leftPressed,
            onPressedChange = onLeftPressedChange,
            modifier = Modifier
                .weight(1f)
                .height(buttonHeight)
        )

        GalagaHoldButton(
            text = "→",
            enabled = canPlay,
            isPressed = rightPressed,
            onPressedChange = onRightPressedChange,
            modifier = Modifier
                .weight(1f)
                .height(buttonHeight)
        )
    }
}

@Composable
private fun GalagaHoldButton(
    text: String,
    enabled: Boolean,
    isPressed: Boolean,
    onPressedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = Color(0xFFFFC107)
) {
    val backgroundColor = when {
        !enabled -> Color(0xFF141722)
        isPressed -> activeColor
        else -> Color(0xFF1C2131)
    }

    val contentColor = when {
        !enabled -> Color(0xFF777777)
        isPressed && activeColor == Color(0xFFFFC107) -> Color.Black
        else -> Color.White
    }

    Box(
        modifier = modifier
            .background(backgroundColor, RoundedCornerShape(8.dp))
            .border(1.dp, Color(0xFF38445D), RoundedCornerShape(8.dp))
            .pointerInput(enabled) {
                try {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = enabled && event.changes.any { it.pressed }
                            onPressedChange(pressed)
                        }
                    }
                } finally {
                    onPressedChange(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

private fun DrawScope.drawGalagaScene(
    playerX: Float,
    enemies: List<GalagaEnemy>,
    playerBullets: List<GalagaBullet>,
    enemyBullets: List<GalagaBullet>,
    bombs: List<GalagaBomb>,
    boss: GalagaBoss?,
    stars: List<GalagaStar>,
    gameTime: Float,
    invincibleTimer: Float,
    status: GalagaStatus
) {
    val scaleX = size.width / GALAGA_WORLD_WIDTH
    val scaleY = size.height / GALAGA_WORLD_HEIGHT

    drawRect(Color(0xFF050711))

    stars.forEachIndexed { index, star ->
        val y = (star.y + gameTime * star.speed) % GALAGA_WORLD_HEIGHT
        val glow = if ((index + (gameTime * 6f).toInt()) % 3 == 0) {
            Color(0xFFE8F6FF)
        } else {
            Color(0xFF5C6E92)
        }
        drawWorldRect(
            x = star.x,
            y = y,
            width = star.size,
            height = star.size,
            color = glow,
            scaleX = scaleX,
            scaleY = scaleY
        )
    }

    enemies.forEach { enemy ->
        drawGalagaEnemy(enemy, scaleX, scaleY, gameTime)
    }

    if (boss != null) {
        drawGalagaBoss(boss, scaleX, scaleY, gameTime)
        drawBossHealthBar(boss, scaleX, scaleY)
    }

    playerBullets.forEach { bullet ->
        drawWorldRect(
            x = bullet.x - 2f,
            y = bullet.y - 12f,
            width = 4f,
            height = 18f,
            color = Color(0xFFFFEB3B),
            scaleX = scaleX,
            scaleY = scaleY
        )
    }

    enemyBullets.forEach { bullet ->
        drawWorldRect(
            x = bullet.x - 3f,
            y = bullet.y - 5f,
            width = 6f,
            height = 10f,
            color = Color(0xFFFF4081),
            scaleX = scaleX,
            scaleY = scaleY
        )
    }

    bombs.forEach { bomb ->
        if (bomb.exploding) {
            val progress = (bomb.explosionTimer / 0.42f).coerceIn(0f, 1f)
            val radius = GALAGA_BOMB_RADIUS * (1.12f - progress * 0.22f)
            drawWorldRect(
                x = bomb.x - radius,
                y = bomb.y - radius,
                width = radius * 2f,
                height = radius * 2f,
                color = Color(0x55FF9800),
                scaleX = scaleX,
                scaleY = scaleY
            )
            drawWorldRect(
                x = bomb.x - 16f,
                y = bomb.y - 16f,
                width = 32f,
                height = 32f,
                color = Color(0xCCFFEB3B),
                scaleX = scaleX,
                scaleY = scaleY
            )
        } else {
            drawWorldRect(bomb.x - 7f, bomb.y - 10f, 14f, 20f, Color(0xFFFF9800), scaleX, scaleY)
            drawWorldRect(bomb.x - 4f, bomb.y - 14f, 8f, 6f, Color(0xFFFFEB3B), scaleX, scaleY)
            drawWorldRect(bomb.x - 10f, bomb.y + 6f, 20f, 5f, Color(0xFFE53935), scaleX, scaleY)
        }
    }

    drawGalagaPlayer(
        x = playerX,
        y = GALAGA_PLAYER_Y,
        scaleX = scaleX,
        scaleY = scaleY,
        gameTime = gameTime,
        invincibleTimer = invincibleTimer
    )

    if (status != GalagaStatus.PLAYING) {
        drawRect(Color(0x77000000))
    }
}

private fun DrawScope.drawGalagaPlayer(
    x: Float,
    y: Float,
    scaleX: Float,
    scaleY: Float,
    gameTime: Float,
    invincibleTimer: Float
) {
    val blinkOff = invincibleTimer > 0f && (gameTime * 16f).toInt() % 2 == 0
    if (blinkOff) {
        return
    }

    drawWorldRect(x - 3f, y - 37f, 6f, 12f, Color(0xFFFFEB3B), scaleX, scaleY)
    drawWorldRect(x - 7f, y - 27f, 14f, 34f, Color(0xFF8BE9FD), scaleX, scaleY)
    drawWorldRect(x - 4f, y - 34f, 8f, 8f, Color(0xFFE53935), scaleX, scaleY)
    drawWorldRect(x - 23f, y - 3f, 16f, 22f, Color(0xFF3278FF), scaleX, scaleY)
    drawWorldRect(x + 7f, y - 3f, 16f, 22f, Color(0xFF3278FF), scaleX, scaleY)
    drawWorldRect(x - 28f, y + 11f, 10f, 13f, Color(0xFFB0C7FF), scaleX, scaleY)
    drawWorldRect(x + 18f, y + 11f, 10f, 13f, Color(0xFFB0C7FF), scaleX, scaleY)
    drawWorldRect(x - 10f, y + 9f, 7f, 12f, Color(0xFFFF9800), scaleX, scaleY)
    drawWorldRect(x + 3f, y + 9f, 7f, 12f, Color(0xFFFF9800), scaleX, scaleY)
}

private fun DrawScope.drawGalagaEnemy(
    enemy: GalagaEnemy,
    scaleX: Float,
    scaleY: Float,
    gameTime: Float
) {
    val bob = sin(gameTime * 5f + enemy.id) * 2f
    val x = enemy.x
    val y = enemy.y + bob
    val wingShift = if (enemy.diving) {
        sin(enemy.diveProgress * PI.toFloat() * 6f) * 3f
    } else {
        sin(gameTime * 8f + enemy.id) * 2f
    }

    when (enemy.type) {
        2 -> {
            drawWorldRect(x - 12f, y - 12f, 24f, 18f, Color(0xFF7C4DFF), scaleX, scaleY)
            drawWorldRect(x - 20f, y - 4f + wingShift, 12f, 18f, Color(0xFF00E5FF), scaleX, scaleY)
            drawWorldRect(x + 8f, y - 4f - wingShift, 12f, 18f, Color(0xFF00E5FF), scaleX, scaleY)
            drawWorldRect(x - 6f, y + 4f, 12f, 12f, Color(0xFFE53935), scaleX, scaleY)
            drawWorldRect(x - 7f, y - 7f, 4f, 4f, Color.White, scaleX, scaleY)
            drawWorldRect(x + 3f, y - 7f, 4f, 4f, Color.White, scaleX, scaleY)
        }

        1 -> {
            drawWorldRect(x - 10f, y - 10f, 20f, 18f, Color(0xFFE91E63), scaleX, scaleY)
            drawWorldRect(x - 22f, y - 2f + wingShift, 14f, 14f, Color(0xFFFFC107), scaleX, scaleY)
            drawWorldRect(x + 8f, y - 2f - wingShift, 14f, 14f, Color(0xFFFFC107), scaleX, scaleY)
            drawWorldRect(x - 5f, y + 8f, 10f, 8f, Color(0xFFFF9800), scaleX, scaleY)
            drawWorldRect(x - 6f, y - 5f, 4f, 4f, Color.Black, scaleX, scaleY)
            drawWorldRect(x + 2f, y - 5f, 4f, 4f, Color.Black, scaleX, scaleY)
        }

        else -> {
            drawWorldRect(x - 9f, y - 9f, 18f, 16f, Color(0xFFFFC107), scaleX, scaleY)
            drawWorldRect(x - 19f, y - 1f + wingShift, 12f, 12f, Color(0xFFE53935), scaleX, scaleY)
            drawWorldRect(x + 7f, y - 1f - wingShift, 12f, 12f, Color(0xFFE53935), scaleX, scaleY)
            drawWorldRect(x - 4f, y + 7f, 8f, 8f, Color(0xFF4CAF50), scaleX, scaleY)
            drawWorldRect(x - 5f, y - 4f, 3f, 3f, Color.Black, scaleX, scaleY)
            drawWorldRect(x + 2f, y - 4f, 3f, 3f, Color.Black, scaleX, scaleY)
        }
    }
}

private fun DrawScope.drawGalagaBoss(
    boss: GalagaBoss,
    scaleX: Float,
    scaleY: Float,
    gameTime: Float
) {
    val x = boss.x
    val y = boss.y + sin(gameTime * 3.2f) * 2f
    val wingPulse = sin(gameTime * 6.5f) * 4f

    drawWorldRect(x - 36f, y - 26f, 72f, 42f, Color(0xFF3F1D80), scaleX, scaleY)
    drawWorldRect(x - 24f, y - 38f, 48f, 20f, Color(0xFF7C4DFF), scaleX, scaleY)
    drawWorldRect(x - 58f, y - 9f + wingPulse, 24f, 30f, Color(0xFF00E5FF), scaleX, scaleY)
    drawWorldRect(x + 34f, y - 9f - wingPulse, 24f, 30f, Color(0xFF00E5FF), scaleX, scaleY)
    drawWorldRect(x - 47f, y + 12f, 18f, 18f, Color(0xFFE53935), scaleX, scaleY)
    drawWorldRect(x + 29f, y + 12f, 18f, 18f, Color(0xFFE53935), scaleX, scaleY)
    drawWorldRect(x - 16f, y + 12f, 32f, 28f, Color(0xFF1A237E), scaleX, scaleY)
    drawWorldRect(x - 22f, y - 17f, 8f, 8f, Color.White, scaleX, scaleY)
    drawWorldRect(x + 14f, y - 17f, 8f, 8f, Color.White, scaleX, scaleY)
    drawWorldRect(x - 7f, y - 6f, 14f, 14f, Color(0xFFFFC107), scaleX, scaleY)
    drawWorldRect(x - 9f, y + 38f, 7f, 14f, Color(0xFFFF9800), scaleX, scaleY)
    drawWorldRect(x + 2f, y + 38f, 7f, 14f, Color(0xFFFF9800), scaleX, scaleY)
}

private fun DrawScope.drawBossHealthBar(
    boss: GalagaBoss,
    scaleX: Float,
    scaleY: Float
) {
    val barX = 42f
    val barY = 18f
    val barWidth = GALAGA_WORLD_WIDTH - 84f
    val fillWidth = barWidth * (boss.hp.toFloat() / boss.maxHp.toFloat()).coerceIn(0f, 1f)

    drawWorldRect(barX - 2f, barY - 2f, barWidth + 4f, 16f, Color(0xFFE8F6FF), scaleX, scaleY)
    drawWorldRect(barX, barY, barWidth, 12f, Color(0xFF101010), scaleX, scaleY)
    drawWorldRect(barX, barY, fillWidth, 12f, Color(0xFFE53935), scaleX, scaleY)
}

private fun DrawScope.drawWorldRect(
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    color: Color,
    scaleX: Float,
    scaleY: Float
) {
    drawRect(
        color = color,
        topLeft = Offset(x * scaleX, y * scaleY),
        size = Size(width * scaleX, height * scaleY)
    )
}

private fun distanceSquared(
    ax: Float,
    ay: Float,
    bx: Float,
    by: Float
): Float {
    val dx = ax - bx
    val dy = ay - by
    return dx * dx + dy * dy
}

private fun absWithin(
    value: Float,
    center: Float,
    radius: Float
): Boolean {
    return abs(value - center) <= radius
}
