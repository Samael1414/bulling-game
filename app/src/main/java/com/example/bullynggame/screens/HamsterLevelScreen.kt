package com.example.bullynggame.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

private const val GRID_SIZE = 4
private const val TARGET_SCORE = 20
private const val MULTI_HIT_START_SCORE = 5
private const val BOMB_START_SCORE = 10
private const val FAST_HAMSTER_START_SCORE = 18

private const val RESPAWN_DELAY_MS = 180L
private const val NORMAL_VISIBLE_MS = 800L
private const val BOMB_VISIBLE_MS = 600L
private const val FAST_VISIBLE_MS = 240L
private const val HIT_STUN_MS = 850L
private const val HIT_FLASH_MS = 180L

private val HAMSTER_PHRASES = listOf(
    "Себя ударь блять",
    "Ты че ахуел?",
    "Че у вас здесь происходит?!",
    "Лысый вообще-то больно",
    "Тебя так же в детстве били?",
    "Блять, снова ты!",
    "Да ну нафиг этот цирк!",
    "Ёбаный в рот, кто это сделал?",
    "Слышь, ты в своем уме?",
    "Ну ты и охуел конкретно"
)

private enum class HamsterStatus {
    PLAYING,
    FAILED,
    COMPLETED
}

private enum class TargetKind {
    HAMSTER,
    BOMB
}

private data class HoleTarget(
    val id: Int,
    val cellIndex: Int,
    val kind: TargetKind,
    val requiredHits: Int,
    val hitCount: Int = 0,
    val isStunned: Boolean = false,
    val isDefeated: Boolean = false,
    val speech: String? = null
)

@Composable
fun HamsterLevelScreen(
    onLevelCompleted: () -> Unit
) {
    var score by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf(HamsterStatus.PLAYING) }
    var target by remember { mutableStateOf<HoleTarget?>(null) }
    var nextTargetId by remember { mutableIntStateOf(1) }
    var lastCellIndex by remember { mutableIntStateOf(-1) }
    var pendingHamsterRequiredHits by remember { mutableIntStateOf(0) }
    var pendingHamsterHitCount by remember { mutableIntStateOf(0) }

    fun randomCellIndex(): Int {
        val availableCells = (0 until GRID_SIZE * GRID_SIZE)
            .filter { it != lastCellIndex }

        val nextCell = availableCells.random()
        lastCellIndex = nextCell

        return nextCell
    }

    fun randomPhrase(): String {
        return HAMSTER_PHRASES.random()
    }

    fun createTarget(): HoleTarget {
        val isFastStage = score >= FAST_HAMSTER_START_SCORE

        if (!isFastStage && pendingHamsterRequiredHits > 0) {
            return HoleTarget(
                id = nextTargetId++,
                cellIndex = randomCellIndex(),
                kind = TargetKind.HAMSTER,
                requiredHits = pendingHamsterRequiredHits,
                hitCount = pendingHamsterHitCount
            )
        }

        val isBombStage = score >= BOMB_START_SCORE && !isFastStage
        val kind = if (isBombStage && Random.nextFloat() < 0.68f) {
            TargetKind.BOMB
        } else {
            TargetKind.HAMSTER
        }

        val requiredHits = if (
            kind == TargetKind.HAMSTER &&
            score >= MULTI_HIT_START_SCORE &&
            !isFastStage
        ) {
            Random.nextInt(2, 5)
        } else {
            1
        }

        return HoleTarget(
            id = nextTargetId++,
            cellIndex = randomCellIndex(),
            kind = kind,
            requiredHits = requiredHits
        )
    }

    fun resetGame() {
        score = 0
        status = HamsterStatus.PLAYING
        target = null
        nextTargetId = 1
        lastCellIndex = -1
        pendingHamsterRequiredHits = 0
        pendingHamsterHitCount = 0
    }

    fun visibleDuration(): Long {
        return when {
            score >= FAST_HAMSTER_START_SCORE -> FAST_VISIBLE_MS
            score >= BOMB_START_SCORE -> BOMB_VISIBLE_MS
            else -> NORMAL_VISIBLE_MS
        }
    }

    fun handleCellTap(cellIndex: Int) {
        val currentTarget = target ?: return

        if (status != HamsterStatus.PLAYING ||
            currentTarget.cellIndex != cellIndex ||
            currentTarget.isStunned ||
            currentTarget.isDefeated
        ) {
            return
        }

        if (currentTarget.kind == TargetKind.BOMB) {
            target = currentTarget.copy(isDefeated = true)
            status = HamsterStatus.FAILED
            return
        }

        val nextHitCount = currentTarget.hitCount + 1
        val isMultiHitStage =
            score >= MULTI_HIT_START_SCORE && score < FAST_HAMSTER_START_SCORE
        val isKilled = nextHitCount >= currentTarget.requiredHits
        val nextScore = if (isKilled) score + 1 else score

        if (isKilled) {
            pendingHamsterRequiredHits = 0
            pendingHamsterHitCount = 0
        } else {
            pendingHamsterRequiredHits = currentTarget.requiredHits
            pendingHamsterHitCount = nextHitCount
        }

        target = currentTarget.copy(
            hitCount = nextHitCount,
            isStunned = true,
            isDefeated = isKilled,
            speech = if (isMultiHitStage) randomPhrase() else null
        )

        if (isKilled) {
            score = nextScore

            if (nextScore >= TARGET_SCORE) {
                status = HamsterStatus.COMPLETED
            }
        }
    }

    LaunchedEffect(
        target?.id,
        target?.isStunned,
        target?.isDefeated,
        status,
        score
    ) {
        if (status != HamsterStatus.PLAYING) {
            return@LaunchedEffect
        }

        val currentTarget = target

        when {
            currentTarget == null -> {
                delay(RESPAWN_DELAY_MS)

                if (target == null && status == HamsterStatus.PLAYING) {
                    target = createTarget()
                }
            }

            currentTarget.isDefeated -> {
                val delayMs = if (currentTarget.speech == null) HIT_FLASH_MS else HIT_STUN_MS
                delay(delayMs)

                if (target?.id == currentTarget.id) {
                    target = null
                }
            }

            currentTarget.isStunned -> {
                delay(HIT_STUN_MS)

                if (target?.id == currentTarget.id) {
                    target = null
                }
            }

            else -> {
                delay(visibleDuration())

                if (target?.id == currentTarget.id &&
                    target?.isStunned == false &&
                    target?.isDefeated == false
                ) {
                    target = null
                }
            }
        }
    }

    AdaptiveScrollableScreen(
        backgroundColor = Color(0xFF101010),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) { isLandscape ->
        val screenInfo = LocalAdaptiveScreenInfo.current
        val fieldSize = when {
            isLandscape && screenInfo.isTablet -> (screenInfo.maxHeight * 0.68f).coerceIn(460.dp, 620.dp)
            isLandscape -> 300.dp
            screenInfo.isTablet -> 500.dp
            else -> 320.dp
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
                        text = "Уровень 4",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Ударь хомяка",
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
                        text = hamsterDifficultyText(score),
                        color = Color(0xFFB0B0B0),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    when (status) {
                        HamsterStatus.PLAYING -> {
                            Text(
                                text = "Тапай по хомяку. Бомбы не трогай.",
                                color = Color(0xFFB0B0B0),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }

                        HamsterStatus.FAILED -> {
                            Text(
                                text = "Бомба сработала.",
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

                        HamsterStatus.COMPLETED -> {
                            Text(
                                text = "Хомяки закончились.",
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

                HamsterGrid(
                    target = target,
                    fieldSize = fieldSize,
                    onTap = { cellIndex -> handleCellTap(cellIndex) }
                )
            }

            return@AdaptiveScrollableScreen
        }

        Text(
            text = "Уровень 4",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Ударь хомяка",
            color = Color(0xFFE0E0E0),
            fontSize = 18.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Очки: $score / $TARGET_SCORE",
            color = Color(0xFFFFC107),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = hamsterDifficultyText(score),
            color = Color(0xFFB0B0B0),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier.size(fieldSize),
            contentAlignment = Alignment.Center
        ) {
            HamsterGrid(
                target = target,
                fieldSize = fieldSize,
                onTap = { cellIndex -> handleCellTap(cellIndex) }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        when (status) {
            HamsterStatus.PLAYING -> {
                Text(
                    text = "Тапай по хомяку. Бомбы не трогай.",
                    color = Color(0xFFB0B0B0),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }

            HamsterStatus.FAILED -> {
                Text(
                    text = "Бомба сработала.",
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

            HamsterStatus.COMPLETED -> {
                Text(
                    text = "Хомяки закончились.",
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
private fun HamsterGrid(
    target: HoleTarget?,
    fieldSize: Dp,
    onTap: (Int) -> Unit
) {
    Box(
        modifier = Modifier.size(fieldSize),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (row in 0 until GRID_SIZE) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (column in 0 until GRID_SIZE) {
                        val cellIndex = row * GRID_SIZE + column

                        HamsterHole(
                            target = target?.takeIf { it.cellIndex == cellIndex },
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f),
                            onTap = { onTap(cellIndex) }
                        )
                    }
                }
            }
        }

        val speech = target?.takeIf { it.isStunned }?.speech
        if (speech != null) {
            SpeechBubble(
                text = speech,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-44).dp)
            )
        }
    }
}

@Composable
private fun HamsterHole(
    target: HoleTarget?,
    modifier: Modifier,
    onTap: () -> Unit
) {
    Box(
        modifier = modifier
            .background(
                color = Color(0xFF2A2119),
                shape = RoundedCornerShape(12.dp)
            )
            .border(
                width = 1.dp,
                color = Color(0xFF5D4037),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onTap() }
            .padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawHoleBackground()

            when (target?.kind) {
                TargetKind.HAMSTER -> drawHamster(target)
                TargetKind.BOMB -> drawBomb(target)
                null -> Unit
            }
        }
    }
}

@Composable
private fun SpeechBubble(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                color = Color.White,
                shape = RoundedCornerShape(18.dp)
            )
            .border(
                width = 2.dp,
                color = Color(0xFF2A2A2A),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color(0xFF1A1A1A),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

private fun DrawScope.drawHoleBackground() {
    drawRoundRect(
        color = Color(0xFF3E2723),
        topLeft = Offset(size.width * 0.08f, size.height * 0.26f),
        size = Size(size.width * 0.84f, size.height * 0.52f),
        cornerRadius = CornerRadius(size.width * 0.28f, size.height * 0.28f)
    )

    drawOval(
        color = Color(0xFF110D0B),
        topLeft = Offset(size.width * 0.16f, size.height * 0.38f),
        size = Size(size.width * 0.68f, size.height * 0.34f)
    )
}

private fun DrawScope.drawHamster(target: HoleTarget) {
    val center = Offset(size.width / 2f, size.height * 0.42f)
    val bodyRadius = size.width * 0.26f
    val bodyColor = if (target.isDefeated || target.isStunned) {
        Color(0xFFB77B46)
    } else {
        Color(0xFFD4945A)
    }

    drawCircle(
        color = Color(0xFF5D4037),
        radius = bodyRadius * 0.46f,
        center = Offset(center.x - bodyRadius * 0.68f, center.y - bodyRadius * 0.54f)
    )

    drawCircle(
        color = Color(0xFF5D4037),
        radius = bodyRadius * 0.46f,
        center = Offset(center.x + bodyRadius * 0.68f, center.y - bodyRadius * 0.54f)
    )

    drawCircle(
        color = bodyColor,
        radius = bodyRadius,
        center = center
    )

    drawOval(
        color = Color(0xFFE8B57A),
        topLeft = Offset(center.x - bodyRadius * 0.38f, center.y - bodyRadius * 0.16f),
        size = Size(bodyRadius * 0.76f, bodyRadius * 0.56f)
    )

    if (target.isDefeated || target.isStunned) {
        drawHitMark(center, bodyRadius)
    } else {
        drawCircle(
            color = Color.Black,
            radius = bodyRadius * 0.07f,
            center = Offset(center.x - bodyRadius * 0.30f, center.y - bodyRadius * 0.18f)
        )

        drawCircle(
            color = Color.Black,
            radius = bodyRadius * 0.07f,
            center = Offset(center.x + bodyRadius * 0.30f, center.y - bodyRadius * 0.18f)
        )

        drawCircle(
            color = Color(0xFF4E342E),
            radius = bodyRadius * 0.09f,
            center = Offset(center.x, center.y + bodyRadius * 0.02f)
        )
    }

    if (target.requiredHits > 1 && !target.isDefeated) {
        drawRoundRect(
            color = Color(0xCC000000),
            topLeft = Offset(size.width * 0.32f, size.height * 0.73f),
            size = Size(size.width * 0.36f, size.height * 0.14f),
            cornerRadius = CornerRadius(14f, 14f)
        )
    }
}

private fun DrawScope.drawHitMark(
    center: Offset,
    radius: Float
) {
    val markCenter = Offset(center.x, center.y - radius * 0.08f)
    val markRadius = radius * 0.82f
    val star = Path().apply {
        moveTo(markCenter.x, markCenter.y - markRadius)
        lineTo(markCenter.x + markRadius * 0.22f, markCenter.y - markRadius * 0.22f)
        lineTo(markCenter.x + markRadius, markCenter.y)
        lineTo(markCenter.x + markRadius * 0.22f, markCenter.y + markRadius * 0.22f)
        lineTo(markCenter.x, markCenter.y + markRadius)
        lineTo(markCenter.x - markRadius * 0.22f, markCenter.y + markRadius * 0.22f)
        lineTo(markCenter.x - markRadius, markCenter.y)
        lineTo(markCenter.x - markRadius * 0.22f, markCenter.y - markRadius * 0.22f)
        close()
    }

    drawPath(
        path = star,
        color = Color(0xFFFFEB3B)
    )

    drawPath(
        path = star,
        color = Color(0xFF6D3A00),
        style = Stroke(width = 2.5f)
    )

    val eyeOffsetX = radius * 0.34f
    val eyeOffsetY = radius * 0.20f
    val eyeSize = radius * 0.13f

    drawLine(
        color = Color.Black,
        start = Offset(center.x - eyeOffsetX - eyeSize, center.y - eyeOffsetY - eyeSize),
        end = Offset(center.x - eyeOffsetX + eyeSize, center.y - eyeOffsetY + eyeSize),
        strokeWidth = 3f
    )

    drawLine(
        color = Color.Black,
        start = Offset(center.x - eyeOffsetX + eyeSize, center.y - eyeOffsetY - eyeSize),
        end = Offset(center.x - eyeOffsetX - eyeSize, center.y - eyeOffsetY + eyeSize),
        strokeWidth = 3f
    )

    drawLine(
        color = Color.Black,
        start = Offset(center.x + eyeOffsetX - eyeSize, center.y - eyeOffsetY - eyeSize),
        end = Offset(center.x + eyeOffsetX + eyeSize, center.y - eyeOffsetY + eyeSize),
        strokeWidth = 3f
    )

    drawLine(
        color = Color.Black,
        start = Offset(center.x + eyeOffsetX + eyeSize, center.y - eyeOffsetY - eyeSize),
        end = Offset(center.x + eyeOffsetX - eyeSize, center.y - eyeOffsetY + eyeSize),
        strokeWidth = 3f
    )
}

private fun DrawScope.drawBomb(target: HoleTarget) {
    val center = Offset(size.width / 2f, size.height * 0.46f)
    val radius = size.width * 0.24f
    val bombColor = if (target.isDefeated) Color(0xFF7A1E1E) else Color(0xFF202020)

    drawCircle(
        color = bombColor,
        radius = radius,
        center = center
    )

    drawCircle(
        color = Color(0xFF4A4A4A),
        radius = radius * 0.28f,
        center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f)
    )

    drawLine(
        color = Color(0xFF4E342E),
        start = Offset(center.x + radius * 0.32f, center.y - radius * 0.76f),
        end = Offset(center.x + radius * 0.78f, center.y - radius * 1.15f),
        strokeWidth = 4f
    )

    drawCircle(
        color = Color(0xFFFFC107),
        radius = radius * 0.13f,
        center = Offset(center.x + radius * 0.88f, center.y - radius * 1.23f)
    )

    if (target.isDefeated) {
        drawLine(
            color = Color(0xFFFFEB3B),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius),
            strokeWidth = 4f
        )

        drawLine(
            color = Color(0xFFFFEB3B),
            start = Offset(center.x + radius, center.y - radius),
            end = Offset(center.x - radius, center.y + radius),
            strokeWidth = 4f
        )
    }
}

private fun hamsterDifficultyText(score: Int): String {
    return when {
        score >= FAST_HAMSTER_START_SCORE -> {
            "Финал: только быстрый хомяк."
        }

        score >= BOMB_START_SCORE -> {
            "Бомбы опасны. Хомяки ещё попадаются."
        }

        score >= MULTI_HIT_START_SCORE -> {
            "Хомяк стал крепче. Бей несколько раз."
        }

        else -> "Обычный режим. Просто бей хомяка."
    }
}
