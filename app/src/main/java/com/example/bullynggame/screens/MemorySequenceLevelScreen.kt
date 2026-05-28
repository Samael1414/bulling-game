package com.example.bullynggame.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

private const val MEMORY_MAX_DIFFICULTY = 5

private enum class MemoryStatus {
    SHOWING,
    INPUT,
    FAILED,
    COMPLETED
}

private data class MemoryPad(
    val baseColor: Color,
    val activeColor: Color
)

private val MEMORY_PADS = listOf(
    MemoryPad(
        baseColor = Color(0xFF7F1D1D),
        activeColor = Color(0xFFFF5A52)
    ),
    MemoryPad(
        baseColor = Color(0xFF173C8C),
        activeColor = Color(0xFF59B8FF)
    ),
    MemoryPad(
        baseColor = Color(0xFF80620A),
        activeColor = Color(0xFFFFF176)
    ),
    MemoryPad(
        baseColor = Color(0xFF155E35),
        activeColor = Color(0xFF69F98B)
    )
)

@Composable
fun MemorySequenceLevelScreen(
    onLevelCompleted: () -> Unit
) {
    var difficulty by remember { mutableIntStateOf(1) }
    var sequence by remember { mutableStateOf(generateMemorySequence(1)) }
    var inputIndex by remember { mutableIntStateOf(0) }
    var highlightedPad by remember { mutableIntStateOf(-1) }
    var showToken by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf(MemoryStatus.SHOWING) }

    fun startDifficulty(nextDifficulty: Int) {
        difficulty = nextDifficulty.coerceIn(1, MEMORY_MAX_DIFFICULTY)
        sequence = generateMemorySequence(difficulty)
        inputIndex = 0
        highlightedPad = -1
        status = MemoryStatus.SHOWING
        showToken += 1
    }

    fun resetLevel() {
        startDifficulty(1)
    }

    fun submitPad(padIndex: Int) {
        if (status != MemoryStatus.INPUT || inputIndex >= sequence.size) {
            return
        }

        if (sequence[inputIndex] != padIndex) {
            highlightedPad = padIndex
            status = MemoryStatus.FAILED
            return
        }

        highlightedPad = padIndex

        val nextInputIndex = inputIndex + 1
        if (nextInputIndex < sequence.size) {
            inputIndex = nextInputIndex
            return
        }

        if (difficulty >= MEMORY_MAX_DIFFICULTY) {
            status = MemoryStatus.COMPLETED
            highlightedPad = -1
        } else {
            highlightedPad = -1
            startDifficulty(difficulty + 1)
        }
    }

    LaunchedEffect(highlightedPad, status) {
        if (status == MemoryStatus.INPUT && highlightedPad >= 0) {
            delay(90L)
            highlightedPad = -1
        }
    }

    LaunchedEffect(status) {
        if (status == MemoryStatus.FAILED) {
            delay(650L)
            resetLevel()
        }
    }

    LaunchedEffect(showToken, status) {
        if (status != MemoryStatus.SHOWING) {
            return@LaunchedEffect
        }

        delay(520L)
        val flashMs = memoryFlashDelayMs(difficulty)
        val gapMs = memoryGapDelayMs(difficulty)

        sequence.forEach { padIndex ->
            highlightedPad = padIndex
            delay(flashMs)
            highlightedPad = -1
            delay(gapMs)
        }

        inputIndex = 0
        status = MemoryStatus.INPUT
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101010))
    ) {
        val isLandscape = maxWidth > maxHeight
        val isTablet = minOf(maxWidth, maxHeight) >= 600.dp
        val topPadding = if (isLandscape) 14.dp else 58.dp
        val titleFontSize = if (isLandscape) 24.sp else 30.sp
        val subtitleFontSize = if (isLandscape) 16.sp else 18.sp
        val statusFontSize = if (isLandscape) 21.sp else 24.sp
        val smallGap = if (isLandscape) 4.dp else 6.dp
        val mediumGap = if (isLandscape) 8.dp else 18.dp
        val barGap = if (isLandscape) 8.dp else 14.dp
        val padGap = if (isLandscape) 8.dp else 12.dp
        val bottomPlaceholderHeight = if (isLandscape) 24.dp else 48.dp

        if (isLandscape) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 18.dp, top = topPadding, end = 18.dp, bottom = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = if (isTablet) 1100.dp else 780.dp)
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(0.85f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                    Text(
                        text = "Уровень 9",
                        color = Color.White,
                        fontSize = titleFontSize,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(smallGap))

                    Text(
                        text = "Цветовая память",
                        color = Color(0xFFE0E0E0),
                        fontSize = subtitleFontSize,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(mediumGap))

                    MemoryDifficultyBar(
                        difficulty = difficulty,
                        maxDifficulty = MEMORY_MAX_DIFFICULTY
                    )

                    Spacer(modifier = Modifier.height(barGap))

                    Text(
                        text = when (status) {
                            MemoryStatus.SHOWING -> "Смотри"
                            MemoryStatus.INPUT -> "Повтори: ${inputIndex + 1} / ${sequence.size}"
                            MemoryStatus.FAILED -> "Ошибка"
                            MemoryStatus.COMPLETED -> "Готово"
                        },
                        color = when (status) {
                            MemoryStatus.SHOWING -> Color(0xFFFFC107)
                            MemoryStatus.INPUT -> Color(0xFF8BE9FD)
                            MemoryStatus.FAILED -> Color(0xFFE53935)
                            MemoryStatus.COMPLETED -> Color(0xFF4CAF50)
                        },
                        fontSize = statusFontSize,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(mediumGap))

                    when (status) {
                        MemoryStatus.FAILED -> {
                            Text(
                                text = "Начинаем заново",
                                color = Color(0xFFE0E0E0),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }

                        MemoryStatus.COMPLETED -> {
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

                        else -> Unit
                    }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(padGap)
                    ) {
                        MEMORY_PADS.chunked(2).forEachIndexed { rowIndex, rowPads ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(padGap)
                            ) {
                                rowPads.forEachIndexed { columnIndex, pad ->
                                    val padIndex = rowIndex * 2 + columnIndex
                                    MemoryPadButton(
                                        pad = pad,
                                        active = highlightedPad == padIndex,
                                        enabled = status == MemoryStatus.INPUT,
                                        onClick = { submitPad(padIndex) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            return@BoxWithConstraints
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = if (isTablet) 680.dp else 620.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(start = 18.dp, top = topPadding, end = 18.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Уровень 9",
                color = Color.White,
                fontSize = titleFontSize,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(smallGap))

            Text(
                text = "Цветовая память",
                color = Color(0xFFE0E0E0),
                fontSize = subtitleFontSize,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(mediumGap))

            MemoryDifficultyBar(
                difficulty = difficulty,
                maxDifficulty = MEMORY_MAX_DIFFICULTY
            )

            Spacer(modifier = Modifier.height(barGap))

            Text(
                text = when (status) {
                    MemoryStatus.SHOWING -> "Смотри"
                    MemoryStatus.INPUT -> "Повтори: ${inputIndex + 1} / ${sequence.size}"
                    MemoryStatus.FAILED -> "Ошибка"
                    MemoryStatus.COMPLETED -> "Готово"
                },
                color = when (status) {
                    MemoryStatus.SHOWING -> Color(0xFFFFC107)
                    MemoryStatus.INPUT -> Color(0xFF8BE9FD)
                    MemoryStatus.FAILED -> Color(0xFFE53935)
                    MemoryStatus.COMPLETED -> Color(0xFF4CAF50)
                },
                fontSize = statusFontSize,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(mediumGap))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(padGap)
            ) {
                MEMORY_PADS.chunked(2).forEachIndexed { rowIndex, rowPads ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(padGap)
                    ) {
                        rowPads.forEachIndexed { columnIndex, pad ->
                            val padIndex = rowIndex * 2 + columnIndex
                            MemoryPadButton(
                                pad = pad,
                                active = highlightedPad == padIndex,
                                enabled = status == MemoryStatus.INPUT,
                                onClick = { submitPad(padIndex) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(mediumGap))

            when (status) {
                MemoryStatus.FAILED -> {
                    Text(
                        text = "Начинаем заново",
                        color = Color(0xFFE0E0E0),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                MemoryStatus.COMPLETED -> {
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

                else -> {
                    Spacer(modifier = Modifier.height(bottomPlaceholderHeight))
                }
            }
        }
    }
}

@Composable
private fun MemoryDifficultyBar(
    difficulty: Int,
    maxDifficulty: Int
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Сложность",
                color = Color(0xFFBDBDBD),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "$difficulty / $maxDifficulty",
                color = Color(0xFFFFC107),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(maxDifficulty) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .background(
                            color = if (index < difficulty) Color(0xFFFFC107) else Color(0xFF2A2A2A),
                            shape = RoundedCornerShape(5.dp)
                        )
                )
            }
        }
    }
}

@Composable
private fun MemoryPadButton(
    pad: MemoryPad,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor = if (active) pad.activeColor else pad.baseColor
    val borderColor = if (active) Color.White else Color(0xFF202020)

    Box(
        modifier = modifier
            .background(
                color = backgroundColor,
                shape = RoundedCornerShape(8.dp)
            )
            .border(
                width = if (active) 6.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(enabled = enabled) {
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
    }
}

private fun generateMemorySequence(difficulty: Int): List<Int> {
    val length = when (difficulty) {
        1 -> 3
        2 -> 4
        3 -> 5
        4 -> 6
        else -> 8
    }

    return List(length) {
        Random.nextInt(MEMORY_PADS.size)
    }
}

private fun memoryFlashDelayMs(difficulty: Int): Long {
    return when (difficulty) {
        1 -> 680L
        2 -> 500L
        3 -> 360L
        4 -> 250L
        else -> 175L
    }
}

private fun memoryGapDelayMs(difficulty: Int): Long {
    return when (difficulty) {
        1 -> 210L
        2 -> 155L
        3 -> 105L
        4 -> 70L
        else -> 45L
    }
}
