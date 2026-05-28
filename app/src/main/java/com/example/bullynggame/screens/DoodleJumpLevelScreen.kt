package com.example.bullynggame.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.random.Random

// Ширина игрового мира в условных единицах.
private const val WORLD_WIDTH = 100f

// Высота видимой области в условных единицах.
// Чем больше значение, тем больше мира видно по вертикали.
private const val VISIBLE_WORLD_HEIGHT = 145f

// Цель уровня.
private const val TARGET_HEIGHT = 10000

// Частота игрового цикла.
// 16 мс примерно 60 FPS.
private const val FRAME_DELAY_MS = 16L

// Гравитация.
// Значение ниже прежнего, чтобы прыжок был медленнее и плавнее.
private const val GRAVITY = 0.11f

// Сила прыжка.
// Уменьшена вместе с гравитацией: высота прыжка остается комфортной, темп медленнее.
private const val JUMP_VELOCITY = 4.1f

// Горизонтальная скорость при удержании кнопки.
// Больше значение = быстрее движение влево/вправо.
private const val HORIZONTAL_MOVE_SPEED = 1.15f

// Чувствительность свайпа.
private const val DRAG_SENSITIVITY = 0.12f

// Размер персонажа в мировых единицах.
private const val PLAYER_WIDTH = 9f
private const val PLAYER_HEIGHT = 12f

// Ширина обычной платформы.
private const val NORMAL_PLATFORM_WIDTH = 22f

// После этой высоты некоторые платформы начинают двигаться.
private const val MOVING_PLATFORMS_AFTER_HEIGHT = 2000

// После этой высоты появляются одноразовые ломающиеся платформы.
private const val BREAKING_PLATFORMS_AFTER_HEIGHT = 4000

// После этой высоты появляются летающие монстры.
private const val MONSTER_AFTER_HEIGHT = 6000

// После этой высоты управление становится инвертированным.
private const val INVERT_CONTROLS_AFTER_HEIGHT = 8000

private const val MONSTER_WIDTH = 13f
private const val MONSTER_HEIGHT = 10f
private const val MONSTER_MOVE_SPEED = 0.36f
private const val MONSTER_VERTICAL_GAP = 170f

// Минимальная дистанция между платформами по высоте.
// Больше значение = сложнее и медленнее набор высоты.
private const val MIN_PLATFORM_GAP = 15

// Максимальная дистанция между платформами по высоте.
private const val MAX_PLATFORM_GAP = 22

// Насколько далеко заранее генерируем платформы.
private const val PLATFORM_GENERATION_EXTRA_HEIGHT = 220f

private enum class DoodleStatus {
    PLAYING,
    FAILED,
    COMPLETED
}

private enum class PlatformType {
    NORMAL,
    MOVING,
    BREAKING
}

private data class Platform(
    val x: Float,
    val y: Float,
    val width: Float,
    val type: PlatformType,
    val direction: Float,
    val isBroken: Boolean = false
)

private data class Monster(
    val x: Float,
    val y: Float,
    val direction: Float,
    val isAlive: Boolean = true
)

@Composable
fun DoodleJumpLevelScreen(
    onLevelCompleted: () -> Unit
) {
    var playerX by remember { mutableFloatStateOf(WORLD_WIDTH / 2f) }
    var playerY by remember { mutableFloatStateOf(18f) }
    var velocityY by remember { mutableFloatStateOf(0f) }

    var cameraBottomY by remember { mutableFloatStateOf(0f) }
    var bestHeight by remember { mutableIntStateOf(0) }

    var status by remember { mutableStateOf(DoodleStatus.PLAYING) }

    // -1 = влево, 0 = нет движения, 1 = вправо.
    var horizontalInput by remember { mutableFloatStateOf(0f) }

    val platforms = remember {
        mutableStateListOf<Platform>()
    }

    val monsters = remember {
        mutableStateListOf<Monster>()
    }

    fun generateInitialPlatforms() {
        platforms.clear()

        platforms.add(
            Platform(
                x = WORLD_WIDTH / 2f - NORMAL_PLATFORM_WIDTH / 2f,
                y = 8f,
                width = NORMAL_PLATFORM_WIDTH,
                type = PlatformType.NORMAL,
                direction = 1f
            )
        )

        var y = 30f
        while (y <= TARGET_HEIGHT + PLATFORM_GENERATION_EXTRA_HEIGHT) {
            val type = when {
                y >= BREAKING_PLATFORMS_AFTER_HEIGHT && Random.nextInt(0, 3) == 0 -> {
                    PlatformType.BREAKING
                }

                y >= MOVING_PLATFORMS_AFTER_HEIGHT && Random.nextInt(0, 3) == 0 -> {
                    PlatformType.MOVING
                }

                else -> PlatformType.NORMAL
            }

            platforms.add(
                Platform(
                    x = Random.nextFloat() * (WORLD_WIDTH - NORMAL_PLATFORM_WIDTH),
                    y = y,
                    width = NORMAL_PLATFORM_WIDTH,
                    type = type,
                    direction = if (Random.nextBoolean()) 1f else -1f
                )
            )

            y += Random.nextInt(MIN_PLATFORM_GAP, MAX_PLATFORM_GAP)
        }
    }

    fun generateInitialMonsters() {
        monsters.clear()

        var y = MONSTER_AFTER_HEIGHT + 40f
        while (y <= TARGET_HEIGHT + PLATFORM_GENERATION_EXTRA_HEIGHT) {
            monsters.add(
                Monster(
                    x = MONSTER_WIDTH / 2f + Random.nextFloat() * (WORLD_WIDTH - MONSTER_WIDTH),
                    y = y,
                    direction = if (Random.nextBoolean()) 1f else -1f
                )
            )

            y += MONSTER_VERTICAL_GAP
        }
    }

    fun generateLevel() {
        generateInitialPlatforms()
        generateInitialMonsters()
    }

    fun resetGame() {
        playerX = WORLD_WIDTH / 2f
        playerY = 18f
        velocityY = 0f
        cameraBottomY = 0f
        bestHeight = 0
        horizontalInput = 0f
        status = DoodleStatus.PLAYING
        generateLevel()
    }

    if (platforms.isEmpty()) {
        generateLevel()
    }

    LaunchedEffect(status) {
        while (status == DoodleStatus.PLAYING) {
            val previousPlayerY = playerY

            velocityY -= GRAVITY
            playerY += velocityY

            val activeHeight = max(bestHeight, playerY.toInt())
            val movingPlatformsActive = activeHeight >= MOVING_PLATFORMS_AFTER_HEIGHT
            val breakingPlatformsActive = activeHeight >= BREAKING_PLATFORMS_AFTER_HEIGHT
            val monstersActive = activeHeight >= MONSTER_AFTER_HEIGHT

            // Плавное горизонтальное движение от зажатых кнопок.
            playerX += horizontalInput * HORIZONTAL_MOVE_SPEED

            // Горизонтальный проход через границы.
            if (playerX < 0f) {
                playerX = WORLD_WIDTH
            } else if (playerX > WORLD_WIDTH) {
                playerX = 0f
            }

            // Движущиеся платформы.
            for (i in platforms.indices) {
                val platform = platforms[i]

                if (movingPlatformsActive &&
                    platform.type == PlatformType.MOVING &&
                    !platform.isBroken
                ) {
                    var nextX = platform.x + platform.direction * 0.24f
                    var nextDirection = platform.direction

                    if (nextX < 0f) {
                        nextX = 0f
                        nextDirection = 1f
                    }

                    if (nextX + platform.width > WORLD_WIDTH) {
                        nextX = WORLD_WIDTH - platform.width
                        nextDirection = -1f
                    }

                    platforms[i] = platform.copy(
                        x = nextX,
                        direction = nextDirection
                    )
                }
            }

            if (monstersActive) {
                val playerLeft = playerX - PLAYER_WIDTH / 2f
                val playerRight = playerX + PLAYER_WIDTH / 2f
                val playerBottom = playerY
                val playerTop = playerY + PLAYER_HEIGHT

                for (i in monsters.indices) {
                    val monster = monsters[i]

                    if (!monster.isAlive) {
                        continue
                    }

                    var nextX = monster.x + monster.direction * MONSTER_MOVE_SPEED
                    var nextDirection = monster.direction
                    val halfMonsterWidth = MONSTER_WIDTH / 2f

                    if (nextX - halfMonsterWidth < 0f) {
                        nextX = halfMonsterWidth
                        nextDirection = 1f
                    }

                    if (nextX + halfMonsterWidth > WORLD_WIDTH) {
                        nextX = WORLD_WIDTH - halfMonsterWidth
                        nextDirection = -1f
                    }

                    val movedMonster = monster.copy(
                        x = nextX,
                        direction = nextDirection
                    )
                    monsters[i] = movedMonster

                    val monsterLeft = movedMonster.x - MONSTER_WIDTH / 2f
                    val monsterRight = movedMonster.x + MONSTER_WIDTH / 2f
                    val monsterBottom = movedMonster.y - MONSTER_HEIGHT / 2f
                    val monsterTop = movedMonster.y + MONSTER_HEIGHT / 2f

                    val overlapsX =
                        playerRight >= monsterLeft &&
                                playerLeft <= monsterRight

                    val overlapsY =
                        playerTop >= monsterBottom &&
                                playerBottom <= monsterTop

                    val landsOnMonster =
                        velocityY < 0f &&
                                previousPlayerY >= monsterTop &&
                                playerY <= monsterTop + 1.2f &&
                                overlapsX

                    if (landsOnMonster) {
                        playerY = monsterTop + 1.2f
                        velocityY = JUMP_VELOCITY
                        monsters[i] = movedMonster.copy(isAlive = false)
                        break
                    }

                    if (overlapsX && overlapsY) {
                        horizontalInput = 0f
                        status = DoodleStatus.FAILED
                        break
                    }
                }
            }

            // Проверка приземления на платформу.
            if (status == DoodleStatus.PLAYING && velocityY < 0f) {
                val playerLeft = playerX - PLAYER_WIDTH / 2f
                val playerRight = playerX + PLAYER_WIDTH / 2f

                for (i in platforms.indices) {
                    val platform = platforms[i]

                    if (platform.isBroken) {
                        continue
                    }

                    val wasAbovePlatform = previousPlayerY >= platform.y
                    val nowAtOrBelowPlatform = playerY <= platform.y + 1.2f

                    val overlapsX =
                        playerRight >= platform.x &&
                                playerLeft <= platform.x + platform.width

                    if (wasAbovePlatform && nowAtOrBelowPlatform && overlapsX) {
                        playerY = platform.y + 1.2f
                        velocityY = JUMP_VELOCITY

                        if (breakingPlatformsActive && platform.type == PlatformType.BREAKING) {
                            platforms[i] = platform.copy(isBroken = true)
                        }

                        break
                    }
                }
            }

            // Камера поднимается за игроком, но не опускается.
            val desiredCameraBottom = playerY - VISIBLE_WORLD_HEIGHT * 0.45f
            cameraBottomY = max(cameraBottomY, desiredCameraBottom.coerceAtLeast(0f))

            bestHeight = max(bestHeight, playerY.toInt())

            if (bestHeight >= TARGET_HEIGHT) {
                horizontalInput = 0f
                status = DoodleStatus.COMPLETED
            }

            if (playerY < cameraBottomY - 14f) {
                horizontalInput = 0f
                status = DoodleStatus.FAILED
            }

            delay(FRAME_DELAY_MS)
        }
    }

    AdaptiveScrollableScreen(
        backgroundColor = Color(0xFF101010),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) { isLandscape ->
        val screenInfo = LocalAdaptiveScreenInfo.current
        val fieldHeight = when {
            isLandscape && screenInfo.isTablet -> (screenInfo.maxHeight * 0.70f).coerceIn(500.dp, 680.dp)
            isLandscape -> 336.dp
            screenInfo.isTablet -> 620.dp
            else -> 360.dp
        }
        val fieldWidth = fieldHeight * (300f / 360f)
        val sidePanelWidth = if (screenInfo.isTablet) 330.dp else 260.dp

        if (isLandscape) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.width(sidePanelWidth),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Уровень 3",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Прыжки отчаяния",
                        color = Color(0xFFE0E0E0),
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Высота: $bestHeight / $TARGET_HEIGHT",
                        color = Color(0xFFFFC107),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = difficultyText(bestHeight),
                        color = Color(0xFFB0B0B0),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    DoodleControls(
                        onLeftPressed = {
                            horizontalInput = if (bestHeight >= INVERT_CONTROLS_AFTER_HEIGHT) 1f else -1f
                        },
                        onRightPressed = {
                            horizontalInput = if (bestHeight >= INVERT_CONTROLS_AFTER_HEIGHT) -1f else 1f
                        },
                        onReleased = {
                            horizontalInput = 0f
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    when (status) {
                        DoodleStatus.PLAYING -> {
                            Text(
                                text = "Зажми кнопку или свайпай по полю.",
                                color = Color(0xFFB0B0B0),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }

                        DoodleStatus.FAILED -> {
                            Text(
                                text = "Падение засчитано.",
                                color = Color(0xFFE53935),
                                fontSize = 15.sp,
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
                                Text(text = "Начать заново")
                            }
                        }

                        DoodleStatus.COMPLETED -> {
                            Text(
                                text = "Допрыгал.",
                                color = Color(0xFF4CAF50),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = onLevelCompleted,
                                modifier = Modifier.height(42.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF4CAF50),
                                    contentColor = Color.White
                                )
                            ) {
                                Text(
                                    text = "Идти дальше",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(18.dp))

                Box(
                    modifier = Modifier
                        .size(width = fieldWidth, height = fieldHeight)
                        .pointerInput(status, bestHeight >= INVERT_CONTROLS_AFTER_HEIGHT) {
                            detectDragGestures(
                                onDrag = { change, dragAmount ->
                                    change.consume()

                                    if (status == DoodleStatus.PLAYING) {
                                        val inputMultiplier = if (bestHeight >= INVERT_CONTROLS_AFTER_HEIGHT) {
                                            -1f
                                        } else {
                                            1f
                                        }

                                        playerX += dragAmount.x * DRAG_SENSITIVITY * inputMultiplier
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    DoodleField(
                        playerX = playerX,
                        playerY = playerY,
                        cameraBottomY = cameraBottomY,
                        platforms = platforms,
                        monsters = monsters,
                        movingPlatformsActive = bestHeight >= MOVING_PLATFORMS_AFTER_HEIGHT,
                        breakingPlatformsActive = bestHeight >= BREAKING_PLATFORMS_AFTER_HEIGHT,
                        monstersActive = bestHeight >= MONSTER_AFTER_HEIGHT,
                        status = status,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            return@AdaptiveScrollableScreen
        }

        Text(
            text = "Уровень 3",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Прыжки отчаяния",
            color = Color(0xFFE0E0E0),
            fontSize = 18.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Высота: $bestHeight / $TARGET_HEIGHT",
            color = Color(0xFFFFC107),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = difficultyText(bestHeight),
            color = Color(0xFFB0B0B0),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .size(width = fieldWidth, height = fieldHeight)
                .pointerInput(status, bestHeight >= INVERT_CONTROLS_AFTER_HEIGHT) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            change.consume()

                            if (status == DoodleStatus.PLAYING) {
                                val inputMultiplier = if (bestHeight >= INVERT_CONTROLS_AFTER_HEIGHT) {
                                    -1f
                                } else {
                                    1f
                                }

                                playerX += dragAmount.x * DRAG_SENSITIVITY * inputMultiplier
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            DoodleField(
                playerX = playerX,
                playerY = playerY,
                cameraBottomY = cameraBottomY,
                platforms = platforms,
                monsters = monsters,
                movingPlatformsActive = bestHeight >= MOVING_PLATFORMS_AFTER_HEIGHT,
                breakingPlatformsActive = bestHeight >= BREAKING_PLATFORMS_AFTER_HEIGHT,
                monstersActive = bestHeight >= MONSTER_AFTER_HEIGHT,
                status = status,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        DoodleControls(
            onLeftPressed = {
                horizontalInput = if (bestHeight >= INVERT_CONTROLS_AFTER_HEIGHT) 1f else -1f
            },
            onRightPressed = {
                horizontalInput = if (bestHeight >= INVERT_CONTROLS_AFTER_HEIGHT) -1f else 1f
            },
            onReleased = {
                horizontalInput = 0f
            }
        )

        Spacer(modifier = Modifier.height(6.dp))

        when (status) {
            DoodleStatus.PLAYING -> {
                Text(
                    text = "Зажми кнопку или свайпай по полю.",
                    color = Color(0xFFB0B0B0),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }

            DoodleStatus.FAILED -> {
                Text(
                    text = "Падение засчитано. Земля была не подарком.",
                    color = Color(0xFFE53935),
                    fontSize = 16.sp,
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
                    Text(text = "Начать заново")
                }
            }

            DoodleStatus.COMPLETED -> {
                Text(
                    text = "Допрыгал.\nНо подарок всё ещё не здесь.",
                    color = Color(0xFF4CAF50),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onLevelCompleted,
                    modifier = Modifier.height(42.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4CAF50),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Идти дальше",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun DoodleControls(
    onLeftPressed: () -> Unit,
    onRightPressed: () -> Unit,
    onReleased: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        HoldDirectionButton(
            text = "←",
            onPressed = onLeftPressed,
            onReleased = onReleased
        )

        Spacer(modifier = Modifier.width(34.dp))

        HoldDirectionButton(
            text = "→",
            onPressed = onRightPressed,
            onReleased = onReleased
        )
    }
}

@Composable
private fun HoldDirectionButton(
    text: String,
    onPressed: () -> Unit,
    onReleased: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(58.dp)
            .clip(CircleShape)
            .background(Color(0xFF2C2C2C))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPressed()

                        try {
                            tryAwaitRelease()
                        } finally {
                            onReleased()
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DoodleField(
    playerX: Float,
    playerY: Float,
    cameraBottomY: Float,
    platforms: List<Platform>,
    monsters: List<Monster>,
    movingPlatformsActive: Boolean,
    breakingPlatformsActive: Boolean,
    monstersActive: Boolean,
    status: DoodleStatus,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
    ) {
        val scaleX = size.width / WORLD_WIDTH
        val scaleY = size.height / VISIBLE_WORLD_HEIGHT

        fun worldToScreenX(worldX: Float): Float {
            return worldX * scaleX
        }

        fun worldToScreenY(worldY: Float): Float {
            return size.height - ((worldY - cameraBottomY) * scaleY)
        }

        drawPaperBackground()

        platforms.forEach { platform ->
            val screenY = worldToScreenY(platform.y)

            if (screenY < -24f || screenY > size.height + 24f) {
                return@forEach
            }

            drawDoodlePlatform(
                x = worldToScreenX(platform.x),
                y = screenY,
                width = platform.width * scaleX,
                height = 12f,
                type = platform.type,
                isBroken = platform.isBroken,
                movingPlatformsActive = movingPlatformsActive,
                breakingPlatformsActive = breakingPlatformsActive
            )
        }

        if (monstersActive) {
            monsters.forEach { monster ->
                if (!monster.isAlive) {
                    return@forEach
                }

                val screenY = worldToScreenY(monster.y)

                if (screenY < -40f || screenY > size.height + 40f) {
                    return@forEach
                }

                drawFlyingMonster(
                    centerX = worldToScreenX(monster.x),
                    centerY = screenY,
                    width = MONSTER_WIDTH * scaleX,
                    height = MONSTER_HEIGHT * scaleY
                )
            }
        }

        drawDoodlePlayer(
            playerX = worldToScreenX(playerX),
            playerY = worldToScreenY(playerY),
            scaleX = scaleX,
            scaleY = scaleY,
            status = status
        )
    }
}

private fun DrawScope.drawPaperBackground() {
    drawRect(
        color = Color(0xFFFFF8E8),
        topLeft = Offset.Zero,
        size = size
    )

    val gridColor = Color(0xFFEEDDBF)
    val smallStep = 18f

    var x = 0f
    while (x <= size.width) {
        drawLine(
            color = gridColor,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = 1f
        )
        x += smallStep
    }

    var y = 0f
    while (y <= size.height) {
        drawLine(
            color = gridColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1f
        )
        y += smallStep
    }

    drawRect(
        color = Color(0xFFBCA98A),
        topLeft = Offset.Zero,
        size = size,
        style = Stroke(width = 4f)
    )
}

private fun DrawScope.drawDoodlePlatform(
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    type: PlatformType,
    isBroken: Boolean,
    movingPlatformsActive: Boolean,
    breakingPlatformsActive: Boolean
) {
    if (isBroken) {
        drawRoundRect(
            color = Color(0xFF795548),
            topLeft = Offset(x + 2f, y + 5f),
            size = Size(width * 0.42f, height * 0.55f),
            cornerRadius = CornerRadius(7f, 7f)
        )

        drawRoundRect(
            color = Color(0xFFA86A35),
            topLeft = Offset(x + width * 0.55f, y + 7f),
            size = Size(width * 0.36f, height * 0.50f),
            cornerRadius = CornerRadius(7f, 7f)
        )

        drawLine(
            color = Color(0xFF4E342E),
            start = Offset(x + width * 0.30f, y + 4f),
            end = Offset(x + width * 0.38f, y + height + 2f),
            strokeWidth = 2f
        )

        drawLine(
            color = Color(0xFF4E342E),
            start = Offset(x + width * 0.68f, y + 5f),
            end = Offset(x + width * 0.60f, y + height + 1f),
            strokeWidth = 2f
        )

        return
    }

    val isMoving = movingPlatformsActive && type == PlatformType.MOVING
    val isBreaking = breakingPlatformsActive && type == PlatformType.BREAKING

    val baseColor = when {
        isBreaking -> Color(0xFFFFA726)
        isMoving -> Color(0xFF42A5F5)
        else -> Color(0xFF5E9F38)
    }

    val shadowColor = when {
        isBreaking -> Color(0xFFB85C18)
        isMoving -> Color(0xFF1976D2)
        else -> Color(0xFF3E6F25)
    }

    val highlightColor = when {
        isBreaking -> Color(0xFFFFE082)
        isMoving -> Color(0xFFB3E5FC)
        else -> Color(0xFFB9E889)
    }

    drawRoundRect(
        color = shadowColor,
        topLeft = Offset(x + 2f, y + 4f),
        size = Size(width, height),
        cornerRadius = CornerRadius(12f, 12f)
    )

    drawRoundRect(
        color = baseColor,
        topLeft = Offset(x, y),
        size = Size(width, height),
        cornerRadius = CornerRadius(12f, 12f)
    )

    drawRoundRect(
        color = highlightColor,
        topLeft = Offset(x + width * 0.12f, y + 2f),
        size = Size(width * 0.55f, height * 0.28f),
        cornerRadius = CornerRadius(8f, 8f)
    )

    drawLine(
        color = Color(0xFF2F5D1D),
        start = Offset(x + 8f, y + height - 2f),
        end = Offset(x + width - 8f, y + height - 2f),
        strokeWidth = 1.8f
    )

    if (isBreaking) {
        drawLine(
            color = Color(0xFF5D2E0A),
            start = Offset(x + width * 0.36f, y + 2f),
            end = Offset(x + width * 0.47f, y + height * 0.62f),
            strokeWidth = 2f
        )

        drawLine(
            color = Color(0xFF5D2E0A),
            start = Offset(x + width * 0.47f, y + height * 0.62f),
            end = Offset(x + width * 0.58f, y + height * 0.20f),
            strokeWidth = 2f
        )
    }
}

private fun DrawScope.drawFlyingMonster(
    centerX: Float,
    centerY: Float,
    width: Float,
    height: Float
) {
    val wingWidth = width * 0.38f
    val bodyRadius = width * 0.30f
    val outlineColor = Color(0xFF23142F)

    drawOval(
        color = Color(0xFF7E57C2),
        topLeft = Offset(centerX - width * 0.62f, centerY - height * 0.18f),
        size = Size(wingWidth, height * 0.46f)
    )

    drawOval(
        color = Color(0xFF7E57C2),
        topLeft = Offset(centerX + width * 0.24f, centerY - height * 0.18f),
        size = Size(wingWidth, height * 0.46f)
    )

    drawCircle(
        color = outlineColor,
        radius = bodyRadius * 1.12f,
        center = Offset(centerX, centerY)
    )

    drawCircle(
        color = Color(0xFF8E24AA),
        radius = bodyRadius,
        center = Offset(centerX, centerY)
    )

    drawCircle(
        color = Color.White,
        radius = width * 0.065f,
        center = Offset(centerX - width * 0.10f, centerY - height * 0.05f)
    )

    drawCircle(
        color = Color.White,
        radius = width * 0.065f,
        center = Offset(centerX + width * 0.10f, centerY - height * 0.05f)
    )

    drawCircle(
        color = Color.Black,
        radius = width * 0.035f,
        center = Offset(centerX - width * 0.08f, centerY - height * 0.04f)
    )

    drawCircle(
        color = Color.Black,
        radius = width * 0.035f,
        center = Offset(centerX + width * 0.12f, centerY - height * 0.04f)
    )

    drawLine(
        color = outlineColor,
        start = Offset(centerX - width * 0.16f, centerY + height * 0.20f),
        end = Offset(centerX + width * 0.16f, centerY + height * 0.20f),
        strokeWidth = 2.5f
    )
}

private fun DrawScope.drawDoodlePlayer(
    playerX: Float,
    playerY: Float,
    scaleX: Float,
    scaleY: Float,
    status: DoodleStatus
) {
    val bodyWidth = PLAYER_WIDTH * scaleX * 1.25f
    val bodyHeight = PLAYER_HEIGHT * scaleY * 1.08f

    val bodyLeft = playerX - bodyWidth / 2f
    val bodyTop = playerY - bodyHeight

    val bodyColor = if (status == DoodleStatus.FAILED) {
        Color(0xFF9E9E9E)
    } else {
        Color(0xFFD4D64A)
    }

    val outlineColor = Color(0xFF2A2A2A)

    val bodyPath = Path().apply {
        moveTo(bodyLeft + bodyWidth * 0.18f, bodyTop + bodyHeight * 0.95f)
        lineTo(bodyLeft + bodyWidth * 0.08f, bodyTop + bodyHeight * 0.30f)
        quadraticBezierTo(
            bodyLeft + bodyWidth * 0.16f,
            bodyTop + bodyHeight * 0.02f,
            bodyLeft + bodyWidth * 0.50f,
            bodyTop
        )
        quadraticBezierTo(
            bodyLeft + bodyWidth * 0.92f,
            bodyTop + bodyHeight * 0.06f,
            bodyLeft + bodyWidth * 0.88f,
            bodyTop + bodyHeight * 0.52f
        )
        lineTo(bodyLeft + bodyWidth * 0.78f, bodyTop + bodyHeight * 0.95f)
        close()
    }

    drawPath(
        path = bodyPath,
        color = bodyColor
    )

    drawPath(
        path = bodyPath,
        color = outlineColor,
        style = Stroke(width = 3f)
    )

    val noseY = bodyTop + bodyHeight * 0.34f

    drawRoundRect(
        color = Color(0xFFEDEB8B),
        topLeft = Offset(bodyLeft + bodyWidth * 0.78f, noseY),
        size = Size(bodyWidth * 0.42f, bodyHeight * 0.16f),
        cornerRadius = CornerRadius(8f, 8f)
    )

    drawRoundRect(
        color = outlineColor,
        topLeft = Offset(bodyLeft + bodyWidth * 0.78f, noseY),
        size = Size(bodyWidth * 0.42f, bodyHeight * 0.16f),
        cornerRadius = CornerRadius(8f, 8f),
        style = Stroke(width = 2.5f)
    )

    drawCircle(
        color = Color.White,
        radius = bodyWidth * 0.10f,
        center = Offset(bodyLeft + bodyWidth * 0.38f, bodyTop + bodyHeight * 0.26f)
    )

    drawCircle(
        color = Color.White,
        radius = bodyWidth * 0.10f,
        center = Offset(bodyLeft + bodyWidth * 0.58f, bodyTop + bodyHeight * 0.27f)
    )

    drawCircle(
        color = Color.Black,
        radius = bodyWidth * 0.045f,
        center = Offset(bodyLeft + bodyWidth * 0.40f, bodyTop + bodyHeight * 0.27f)
    )

    drawCircle(
        color = Color.Black,
        radius = bodyWidth * 0.045f,
        center = Offset(bodyLeft + bodyWidth * 0.60f, bodyTop + bodyHeight * 0.28f)
    )

    val legY = bodyTop + bodyHeight * 0.96f

    drawLine(
        color = outlineColor,
        start = Offset(bodyLeft + bodyWidth * 0.30f, legY),
        end = Offset(bodyLeft + bodyWidth * 0.30f, legY + 12f),
        strokeWidth = 3f
    )

    drawLine(
        color = outlineColor,
        start = Offset(bodyLeft + bodyWidth * 0.62f, legY),
        end = Offset(bodyLeft + bodyWidth * 0.62f, legY + 12f),
        strokeWidth = 3f
    )

    drawLine(
        color = outlineColor,
        start = Offset(bodyLeft + bodyWidth * 0.25f, legY + 12f),
        end = Offset(bodyLeft + bodyWidth * 0.38f, legY + 12f),
        strokeWidth = 3f
    )

    drawLine(
        color = outlineColor,
        start = Offset(bodyLeft + bodyWidth * 0.57f, legY + 12f),
        end = Offset(bodyLeft + bodyWidth * 0.70f, legY + 12f),
        strokeWidth = 3f
    )
}

private fun difficultyText(height: Int): String {
    return when {
        height >= INVERT_CONTROLS_AFTER_HEIGHT -> {
            "Всё сразу: платформы, монстры и обратное управление."
        }

        height >= MONSTER_AFTER_HEIGHT -> {
            "Появились монстры. Прыгай на них сверху."
        }

        height >= BREAKING_PLATFORMS_AFTER_HEIGHT -> {
            "Оранжевые платформы ломаются после прыжка."
        }

        height >= MOVING_PLATFORMS_AFTER_HEIGHT -> {
            "Некоторые платформы двигаются."
        }

        else -> "Обычный режим. Просто прыгай вверх."
    }
}
