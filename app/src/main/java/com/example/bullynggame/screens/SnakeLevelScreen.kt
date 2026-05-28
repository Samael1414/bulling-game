package com.example.bullynggame.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

// Размер поля. 18 = поле 18x18 клеток.
private const val FIELD_SIZE = 18

// Цель уровня.
// Для теста сейчас 6.
// Для финала поставь 20.
private const val TARGET_SCORE = 1

// До этого количества очков можно проходить сквозь границы поля.
// Для теста сейчас 3.
// Для финала можно поставить 5.
private const val BORDER_PORTAL_UNTIL_SCORE = 3

// С какого количества очков ускоряется змейка.
// Для финала можно поставить 5.
private const val SPEED_UP_SCORE = 1

// С какого количества очков управление инвертируется.
// Для финала можно поставить 8.
private const val INVERT_CONTROLS_SCORE = 2

// С какого количества очков появляются стены.
// Для финала можно поставить 12.
private const val WALLS_SCORE = 3

// С какого количества очков яблоко начинает иногда убегать.
// Для финала можно поставить 16.
private const val RUNNING_APPLE_SCORE = 4

// Начальная длительность одного шага змейки.
// Больше число = медленнее и плавнее.
private const val START_TICK_DURATION_MS = 360L

// Длительность шага после ускорения.
private const val SPEED_UP_TICK_DURATION_MS = 310L

// Длительность шага после инверсии управления.
private const val INVERTED_TICK_DURATION_MS = 270L

// Длительность шага после появления стен.
private const val WALLS_TICK_DURATION_MS = 230L

// Длительность шага после убегающего яблока.
private const val FINAL_TICK_DURATION_MS = 200L

// Размер игрового поля на экране.
private val FIELD_VIEW_SIZE = 320.dp

private data class Cell(
    val x: Int,
    val y: Int
)

private enum class SnakeDirection {
    UP,
    DOWN,
    LEFT,
    RIGHT
}

private enum class SnakeStatus {
    PLAYING,
    FAILED,
    COMPLETED
}

@Composable
fun SnakeLevelScreen(
    onLevelCompleted: () -> Unit
) {
    var score by remember { mutableIntStateOf(0) }
    var movingDirection by remember { mutableStateOf(SnakeDirection.RIGHT) }
    var queuedDirection by remember { mutableStateOf(SnakeDirection.RIGHT) }
    var status by remember { mutableStateOf(SnakeStatus.PLAYING) }
    var apple by remember { mutableStateOf(Cell(12, 9)) }

    var tickDurationMs by remember { mutableLongStateOf(START_TICK_DURATION_MS) }

    var previousSnake by remember {
        mutableStateOf(
            listOf(
                Cell(5, 9),
                Cell(4, 9),
                Cell(3, 9)
            )
        )
    }

    val moveProgress = remember { Animatable(1f) }

    val snake = remember {
        mutableStateListOf(
            Cell(5, 9),
            Cell(4, 9),
            Cell(3, 9)
        )
    }

    val walls = remember {
        mutableStateListOf<Cell>()
    }

    fun resetGame() {
        score = 0
        movingDirection = SnakeDirection.RIGHT
        queuedDirection = SnakeDirection.RIGHT
        status = SnakeStatus.PLAYING
        apple = Cell(12, 9)
        tickDurationMs = START_TICK_DURATION_MS

        snake.clear()
        snake.add(Cell(5, 9))
        snake.add(Cell(4, 9))
        snake.add(Cell(3, 9))

        previousSnake = snake.toList()
        walls.clear()
    }

    fun generateApple(): Cell {
        repeat(300) {
            val candidate = Cell(
                x = Random.nextInt(0, FIELD_SIZE),
                y = Random.nextInt(0, FIELD_SIZE)
            )

            if (!snake.contains(candidate) && !walls.contains(candidate)) {
                return candidate
            }
        }

        return Cell(0, 0)
    }

    fun addWallsIfNeeded(newScore: Int) {
        if (newScore < WALLS_SCORE || walls.isNotEmpty()) {
            return
        }

        for (i in 4..13) {
            walls.add(Cell(i, 5))
            walls.add(Cell(i, 13))
        }

        for (i in 7..10) {
            walls.add(Cell(4, i))
            walls.add(Cell(13, i))
        }
    }

    fun applyDifficulty(newScore: Int) {
        tickDurationMs = when {
            newScore >= RUNNING_APPLE_SCORE -> FINAL_TICK_DURATION_MS
            newScore >= WALLS_SCORE -> WALLS_TICK_DURATION_MS
            newScore >= INVERT_CONTROLS_SCORE -> INVERTED_TICK_DURATION_MS
            newScore >= SPEED_UP_SCORE -> SPEED_UP_TICK_DURATION_MS
            else -> START_TICK_DURATION_MS
        }

        addWallsIfNeeded(newScore)
    }

    fun requestDirection(rawDirection: SnakeDirection) {
        if (status != SnakeStatus.PLAYING) {
            return
        }

        val requestedDirection = if (score >= INVERT_CONTROLS_SCORE) {
            invertDirection(rawDirection)
        } else {
            rawDirection
        }

        /*
         * Проверяем разворот не от последней нажатой кнопки,
         * а от фактического направления движения.
         * Это запрещает быстрый разворот в собственное тело между тиками.
         */
        if (!isOppositeDirection(movingDirection, requestedDirection)) {
            queuedDirection = requestedDirection
        }
    }

    fun moveSnakeOneCell(): Boolean {
        if (status != SnakeStatus.PLAYING) {
            return false
        }

        movingDirection = queuedDirection

        val head = snake.first()

        val rawNextHead = when (movingDirection) {
            SnakeDirection.UP -> Cell(head.x, head.y - 1)
            SnakeDirection.DOWN -> Cell(head.x, head.y + 1)
            SnakeDirection.LEFT -> Cell(head.x - 1, head.y)
            SnakeDirection.RIGHT -> Cell(head.x + 1, head.y)
        }

        val canPassThroughBorders = score < BORDER_PORTAL_UNTIL_SCORE

        val hitBorder =
            rawNextHead.x < 0 ||
                    rawNextHead.y < 0 ||
                    rawNextHead.x >= FIELD_SIZE ||
                    rawNextHead.y >= FIELD_SIZE

        val didTeleportThroughBorder = canPassThroughBorders && hitBorder

        val nextHead = if (canPassThroughBorders) {
            Cell(
                x = when {
                    rawNextHead.x < 0 -> FIELD_SIZE - 1
                    rawNextHead.x >= FIELD_SIZE -> 0
                    else -> rawNextHead.x
                },
                y = when {
                    rawNextHead.y < 0 -> FIELD_SIZE - 1
                    rawNextHead.y >= FIELD_SIZE -> 0
                    else -> rawNextHead.y
                }
            )
        } else {
            rawNextHead
        }

        if (!canPassThroughBorders && hitBorder) {
            status = SnakeStatus.FAILED
            return false
        }

        val eatsApple = nextHead == apple

        val snakeBodyForCollision = if (eatsApple) {
            snake
        } else {
            snake.dropLast(1)
        }

        val hitSelf = snakeBodyForCollision.contains(nextHead)
        val hitWall = walls.contains(nextHead)

        if (hitSelf || hitWall) {
            status = SnakeStatus.FAILED
            return false
        }

        snake.add(0, nextHead)

        if (eatsApple) {
            val newScore = score + 1
            score = newScore

            if (newScore >= TARGET_SCORE) {
                status = SnakeStatus.COMPLETED
                return didTeleportThroughBorder
            }

            applyDifficulty(newScore)
            apple = generateApple()
        } else {
            snake.removeAt(snake.lastIndex)
        }

        return didTeleportThroughBorder
    }

    val latestTickDurationMs by rememberUpdatedState(newValue = tickDurationMs)

    LaunchedEffect(status) {
        while (status == SnakeStatus.PLAYING) {
            previousSnake = snake.toList()
            moveProgress.snapTo(0f)

            val didTeleportThroughBorder = moveSnakeOneCell()

            if (status == SnakeStatus.PLAYING &&
                score >= RUNNING_APPLE_SCORE &&
                Random.nextInt(0, 4) == 0
            ) {
                apple = generateApple()
            }

            if (didTeleportThroughBorder) {
                // При проходе через край не анимируем через всё поле.
                previousSnake = snake.toList()
                moveProgress.snapTo(1f)
            } else {
                moveProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = latestTickDurationMs.toInt(),
                        easing = LinearEasing
                    )
                )
            }

            delay(8L)
        }
    }

    AdaptiveScrollableScreen(
        backgroundColor = Color(0xFF101010),
        contentPadding = PaddingValues(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) { isLandscape ->
        val screenInfo = LocalAdaptiveScreenInfo.current
        val fieldViewSize = when {
            isLandscape && screenInfo.isTablet -> (screenInfo.maxHeight * 0.68f).coerceIn(460.dp, 620.dp)
            isLandscape -> 300.dp
            screenInfo.isTablet -> 500.dp
            else -> FIELD_VIEW_SIZE
        }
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
                        text = "Уровень 2",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Змейка страдания",
                        color = Color(0xFFE0E0E0),
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Очки: $score / $TARGET_SCORE",
                        color = Color(0xFFFFC107),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = difficultyText(score),
                        color = Color(0xFFB0B0B0),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    SnakeControlPad(
                        onUp = { requestDirection(SnakeDirection.UP) },
                        onDown = { requestDirection(SnakeDirection.DOWN) },
                        onLeft = { requestDirection(SnakeDirection.LEFT) },
                        onRight = { requestDirection(SnakeDirection.RIGHT) }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    when (status) {
                        SnakeStatus.PLAYING -> {
                            Text(
                                text = if (score >= INVERT_CONTROLS_SCORE) {
                                    "Управление инвертировано. Кнопки тоже врут."
                                } else {
                                    "Кнопки или свайпы по полю."
                                },
                                color = Color(0xFFB0B0B0),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }

                        SnakeStatus.FAILED -> {
                            Text(
                                text = "Ты врезался.",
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

                        SnakeStatus.COMPLETED -> {
                            Text(
                                text = "Прошёл.",
                                color = Color(0xFF4CAF50),
                                fontSize = 16.sp,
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
                                Text(text = "Идти дальше")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(18.dp))

                Box(
                    modifier = Modifier
                        .size(fieldViewSize)
                        .pointerInput(score, status, movingDirection) {
                            var dragX = 0f
                            var dragY = 0f

                            detectDragGestures(
                                onDragStart = {
                                    dragX = 0f
                                    dragY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()

                                    dragX += dragAmount.x
                                    dragY += dragAmount.y

                                    val absX = abs(dragX)
                                    val absY = abs(dragY)

                                    if (absX < 55f && absY < 55f) {
                                        return@detectDragGestures
                                    }

                                    val rawDirection = if (absX > absY) {
                                        if (dragX > 0f) SnakeDirection.RIGHT else SnakeDirection.LEFT
                                    } else {
                                        if (dragY > 0f) SnakeDirection.DOWN else SnakeDirection.UP
                                    }

                                    requestDirection(rawDirection)

                                    dragX = 0f
                                    dragY = 0f
                                },
                                onDragEnd = {
                                    dragX = 0f
                                    dragY = 0f
                                },
                                onDragCancel = {
                                    dragX = 0f
                                    dragY = 0f
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    SnakeField(
                        previousSnake = previousSnake,
                        snake = snake,
                        moveProgress = moveProgress.value,
                        apple = apple,
                        walls = walls,
                        status = status,
                        direction = movingDirection,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            return@AdaptiveScrollableScreen
        }

        Text(
            text = "Уровень 2",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Змейка страдания",
            color = Color(0xFFE0E0E0),
            fontSize = 18.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Очки: $score / $TARGET_SCORE",
            color = Color(0xFFFFC107),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = difficultyText(score),
            color = Color(0xFFB0B0B0),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .size(fieldViewSize)
                .pointerInput(score, status, movingDirection) {
                    var dragX = 0f
                    var dragY = 0f

                    detectDragGestures(
                        onDragStart = {
                            dragX = 0f
                            dragY = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()

                            dragX += dragAmount.x
                            dragY += dragAmount.y

                            val absX = abs(dragX)
                            val absY = abs(dragY)

                            if (absX < 55f && absY < 55f) {
                                return@detectDragGestures
                            }

                            val rawDirection = if (absX > absY) {
                                if (dragX > 0f) SnakeDirection.RIGHT else SnakeDirection.LEFT
                            } else {
                                if (dragY > 0f) SnakeDirection.DOWN else SnakeDirection.UP
                            }

                            requestDirection(rawDirection)

                            dragX = 0f
                            dragY = 0f
                        },
                        onDragEnd = {
                            dragX = 0f
                            dragY = 0f
                        },
                        onDragCancel = {
                            dragX = 0f
                            dragY = 0f
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            SnakeField(
                previousSnake = previousSnake,
                snake = snake,
                moveProgress = moveProgress.value,
                apple = apple,
                walls = walls,
                status = status,
                direction = movingDirection,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        SnakeControlPad(
            onUp = { requestDirection(SnakeDirection.UP) },
            onDown = { requestDirection(SnakeDirection.DOWN) },
            onLeft = { requestDirection(SnakeDirection.LEFT) },
            onRight = { requestDirection(SnakeDirection.RIGHT) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        when (status) {
            SnakeStatus.PLAYING -> {
                Text(
                    text = if (score >= INVERT_CONTROLS_SCORE) {
                        "Внимание: управление инвертировано. Кнопки тоже врут."
                    } else {
                        "Управление кнопками или свайпами по полю."
                    },
                    color = Color(0xFFB0B0B0),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }

            SnakeStatus.FAILED -> {
                Text(
                    text = "Ты врезался. Змейка не прощает.",
                    color = Color(0xFFE53935),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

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

            SnakeStatus.COMPLETED -> {
                Text(
                    text = "Прошёл. Но это ещё не подарок.",
                    color = Color(0xFF4CAF50),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onLevelCompleted,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4CAF50),
                        contentColor = Color.White
                    )
                ) {
                    Text(text = "Идти дальше")
                }
            }
        }
    }
}

@Composable
private fun SnakeControlPad(
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        DirectionButton(
            text = "↑",
            onClick = onUp
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            DirectionButton(
                text = "←",
                onClick = onLeft
            )

            Spacer(modifier = Modifier.width(14.dp))

            DirectionButton(
                text = "↓",
                onClick = onDown
            )

            Spacer(modifier = Modifier.width(14.dp))

            DirectionButton(
                text = "→",
                onClick = onRight
            )
        }
    }
}

@Composable
private fun DirectionButton(
    text: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.size(52.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF2C2C2C),
            contentColor = Color.White
        ),
        contentPadding = ButtonDefaults.ContentPadding
    ) {
        Text(
            text = text,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SnakeField(
    previousSnake: List<Cell>,
    snake: List<Cell>,
    moveProgress: Float,
    apple: Cell,
    walls: List<Cell>,
    status: SnakeStatus,
    direction: SnakeDirection,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
    ) {
        val cellSize = size.width / FIELD_SIZE

        // Простое зелёное поле без сетки и кустов.
        drawRect(
            color = Color(0xFFA7D957),
            topLeft = Offset.Zero,
            size = size
        )

        drawRect(
            color = Color(0xFF6E9D34),
            topLeft = Offset.Zero,
            size = size,
            style = Stroke(width = 4f)
        )

        walls.forEach { wall ->
            drawRoundRect(
                color = Color(0xFF6D4C41),
                topLeft = Offset(
                    x = wall.x * cellSize + 2f,
                    y = wall.y * cellSize + 2f
                ),
                size = Size(
                    width = cellSize - 4f,
                    height = cellSize - 4f
                )
            )
        }

        drawCircle(
            color = Color(0xFFD32F2F),
            radius = cellSize * 0.34f,
            center = Offset(
                x = apple.x * cellSize + cellSize / 2f,
                y = apple.y * cellSize + cellSize / 2f
            )
        )

        drawCircle(
            color = Color(0xFFFFCDD2),
            radius = cellSize * 0.10f,
            center = Offset(
                x = apple.x * cellSize + cellSize * 0.40f,
                y = apple.y * cellSize + cellSize * 0.36f
            )
        )

        if (snake.isEmpty()) {
            return@Canvas
        }

        val snakeCenters = snake.mapIndexed { index, currentCell ->
            val previousCell = previousSnake.getOrNull(index) ?: currentCell

            val topLeft = interpolatedCellOffset(
                previousCell = previousCell,
                currentCell = currentCell,
                progress = moveProgress,
                cellSize = cellSize
            )

            Offset(
                x = topLeft.x + cellSize / 2f,
                y = topLeft.y + cellSize / 2f
            )
        }

        val bodyColor = if (status == SnakeStatus.FAILED) {
            Color(0xFF777777)
        } else {
            Color(0xFF5E7CE2)
        }

        val bodyShadowColor = if (status == SnakeStatus.FAILED) {
            Color(0xFF5C5C5C)
        } else {
            Color(0xFF4766CF)
        }

        val headColor = if (status == SnakeStatus.FAILED) {
            Color(0xFF909090)
        } else {
            Color(0xFF7792FF)
        }

        val bodyStrokeWidth = cellSize * 0.72f
        val shadowStrokeWidth = cellSize * 0.82f

        for (i in snakeCenters.lastIndex downTo 1) {
            val start = snakeCenters[i]
            val end = snakeCenters[i - 1]

            if (shouldDrawSnakeSegment(start, end, cellSize)) {
                drawLine(
                    color = bodyShadowColor,
                    start = start,
                    end = end,
                    strokeWidth = shadowStrokeWidth,
                    cap = StrokeCap.Round
                )
            }
        }

        for (i in snakeCenters.lastIndex downTo 1) {
            val start = snakeCenters[i]
            val end = snakeCenters[i - 1]

            if (shouldDrawSnakeSegment(start, end, cellSize)) {
                drawLine(
                    color = bodyColor,
                    start = start,
                    end = end,
                    strokeWidth = bodyStrokeWidth,
                    cap = StrokeCap.Round
                )
            }
        }

        snakeCenters.forEachIndexed { index, center ->
            drawCircle(
                color = if (index == 0) headColor else bodyColor,
                radius = if (index == 0) cellSize * 0.47f else cellSize * 0.36f,
                center = center
            )
        }

        val headCenter = snakeCenters.first()
        val headRadius = cellSize * 0.47f

        drawCircle(
            color = bodyShadowColor,
            radius = headRadius * 1.05f,
            center = Offset(
                x = headCenter.x + cellSize * 0.03f,
                y = headCenter.y + cellSize * 0.03f
            )
        )

        drawCircle(
            color = headColor,
            radius = headRadius,
            center = headCenter
        )

        val eyeRadius = cellSize * 0.08f
        val pupilRadius = cellSize * 0.04f

        val eyeOffsets = when (direction) {
            SnakeDirection.UP -> listOf(
                Offset(-cellSize * 0.18f, -cellSize * 0.22f),
                Offset(cellSize * 0.18f, -cellSize * 0.22f)
            )

            SnakeDirection.DOWN -> listOf(
                Offset(-cellSize * 0.18f, cellSize * 0.22f),
                Offset(cellSize * 0.18f, cellSize * 0.22f)
            )

            SnakeDirection.LEFT -> listOf(
                Offset(-cellSize * 0.22f, -cellSize * 0.18f),
                Offset(-cellSize * 0.22f, cellSize * 0.18f)
            )

            SnakeDirection.RIGHT -> listOf(
                Offset(cellSize * 0.22f, -cellSize * 0.18f),
                Offset(cellSize * 0.22f, cellSize * 0.18f)
            )
        }

        eyeOffsets.forEach { eyeOffset ->
            val eyeCenter = Offset(
                x = headCenter.x + eyeOffset.x,
                y = headCenter.y + eyeOffset.y
            )

            drawCircle(
                color = Color.White,
                radius = eyeRadius,
                center = eyeCenter
            )

            drawCircle(
                color = Color.Black,
                radius = pupilRadius,
                center = eyeCenter
            )
        }
    }
}

private fun interpolatedCellOffset(
    previousCell: Cell,
    currentCell: Cell,
    progress: Float,
    cellSize: Float
): Offset {
    val dx = abs(currentCell.x - previousCell.x)
    val dy = abs(currentCell.y - previousCell.y)

    val isTeleportThroughBorder = dx > 1 || dy > 1

    if (isTeleportThroughBorder) {
        return Offset(
            x = currentCell.x * cellSize,
            y = currentCell.y * cellSize
        )
    }

    val x = previousCell.x + (currentCell.x - previousCell.x) * progress
    val y = previousCell.y + (currentCell.y - previousCell.y) * progress

    return Offset(
        x = x * cellSize,
        y = y * cellSize
    )
}

private fun shouldDrawSnakeSegment(
    start: Offset,
    end: Offset,
    cellSize: Float
): Boolean {
    val dx = abs(start.x - end.x)
    val dy = abs(start.y - end.y)

    return dx <= cellSize * 1.5f && dy <= cellSize * 1.5f
}

private fun difficultyText(score: Int): String {
    return when {
        score >= RUNNING_APPLE_SCORE -> "Усложнение: скорость высокая, стены есть, яблоко иногда убегает."
        score >= WALLS_SCORE -> "Усложнение: появились стены."
        score >= INVERT_CONTROLS_SCORE -> "Усложнение: управление инвертировано."
        score >= SPEED_UP_SCORE -> "Усложнение: скорость увеличена."
        else -> "Пока всё честно. Но это временно."
    }
}

private fun invertDirection(direction: SnakeDirection): SnakeDirection {
    return when (direction) {
        SnakeDirection.UP -> SnakeDirection.DOWN
        SnakeDirection.DOWN -> SnakeDirection.UP
        SnakeDirection.LEFT -> SnakeDirection.RIGHT
        SnakeDirection.RIGHT -> SnakeDirection.LEFT
    }
}

private fun isOppositeDirection(
    current: SnakeDirection,
    next: SnakeDirection
): Boolean {
    return when (current) {
        SnakeDirection.UP -> next == SnakeDirection.DOWN
        SnakeDirection.DOWN -> next == SnakeDirection.UP
        SnakeDirection.LEFT -> next == SnakeDirection.RIGHT
        SnakeDirection.RIGHT -> next == SnakeDirection.LEFT
    }
}
