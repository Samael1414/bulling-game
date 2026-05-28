package com.example.bullynggame.screens

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bullynggame.components.BoltWithRotatingNut
import kotlin.math.abs
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults

@Composable
fun NutsLevelScreen(
    onLevelCompleted: () -> Unit
) {
    val totalNuts = 1
    val turnsPerNut = 1
    val requiredSwipeDistancePx = 170f

    var currentNut by remember { mutableIntStateOf(1) }
    var currentTurnProgress by remember { mutableIntStateOf(0) }
    var totalTurns by remember { mutableIntStateOf(0) }

    val isLevelCompleted = currentNut > totalNuts

    AdaptiveScrollableScreen(
        backgroundColor = Color(0xFF141414),
        contentPadding = PaddingValues(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) { isLandscape ->
        val screenInfo = LocalAdaptiveScreenInfo.current
        val nutViewSize = when {
            isLandscape && screenInfo.isTablet -> (screenInfo.maxHeight * 0.62f).coerceIn(400.dp, 560.dp)
            isLandscape -> 250.dp
            screenInfo.isTablet -> 420.dp
            else -> 280.dp
        }
        val sidePanelWidth = if (screenInfo.isTablet) 330.dp else 260.dp

        if (isLandscape && !isLevelCompleted) {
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
                        text = "Уровень 1",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Открути гайки, чтобы открыть ящик.",
                        color = Color(0xFFE0E0E0),
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Гайка $currentNut / $totalNuts",
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Прокрутка: $currentTurnProgress / $turnsPerNut",
                        color = Color(0xFFFFC107),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = { currentTurnProgress / turnsPerNut.toFloat() },
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFFFFC107),
                        trackColor = Color(0xFF333333)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Свайп вправо, потом влево. Один длинный свайп не считается за много.",
                        color = Color(0xFFB0B0B0),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Всего мучений: $totalTurns",
                        color = Color(0xFF777777),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.size(18.dp))

                Box(
                    modifier = Modifier
                        .size(nutViewSize)
                        .pointerInput(currentNut) {
                            var accumulatedX = 0f
                            var accumulatedY = 0f
                            var lastAcceptedDirection = 0

                            detectDragGestures(
                                onDragStart = {
                                    accumulatedX = 0f
                                    accumulatedY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()

                                    accumulatedX += dragAmount.x
                                    accumulatedY += dragAmount.y

                                    val absX = abs(accumulatedX)
                                    val absY = abs(accumulatedY)

                                    val isHorizontalSwipe =
                                        absX >= requiredSwipeDistancePx && absX > absY * 1.8f

                                    if (!isHorizontalSwipe) {
                                        return@detectDragGestures
                                    }

                                    val direction = if (accumulatedX > 0f) 1 else -1
                                    val isCorrectDirection =
                                        lastAcceptedDirection == 0 || direction != lastAcceptedDirection

                                    if (isCorrectDirection) {
                                        currentTurnProgress += 1
                                        totalTurns += 1
                                        lastAcceptedDirection = direction

                                        if (currentTurnProgress >= turnsPerNut) {
                                            currentNut += 1
                                            currentTurnProgress = 0
                                            lastAcceptedDirection = 0
                                        }
                                    }

                                    accumulatedX = 0f
                                    accumulatedY = 0f
                                },
                                onDragEnd = {
                                    accumulatedX = 0f
                                    accumulatedY = 0f
                                },
                                onDragCancel = {
                                    accumulatedX = 0f
                                    accumulatedY = 0f
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BoltWithRotatingNut(
                        progress = currentTurnProgress,
                        maxProgress = turnsPerNut
                    )
                }
            }

            return@AdaptiveScrollableScreen
        }

        if (isLevelCompleted) {
            Text(
                text = "Ящик почти сдался",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Все 10 гаек откручены.\nНо это было только начало.",
                color = Color(0xFFE0E0E0),
                fontSize = 18.sp,
                textAlign = TextAlign.Center,
                lineHeight = 26.sp
            )

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = onLevelCompleted,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE53935),
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Идти дальше",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            return@AdaptiveScrollableScreen
        }

        Text(
            text = "Уровень 1",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Открути гайки, чтобы открыть ящик.",
            color = Color(0xFFE0E0E0),
            fontSize = 17.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Гайка $currentNut / $totalNuts",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Прокрутка: $currentTurnProgress / $turnsPerNut",
            color = Color(0xFFFFC107),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        LinearProgressIndicator(
            progress = {
                currentTurnProgress / turnsPerNut.toFloat()
            },
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFFFFC107),
            trackColor = Color(0xFF333333)
        )

        Spacer(modifier = Modifier.height(32.dp))

        Box(
            modifier = Modifier
                .size(nutViewSize)
                .pointerInput(currentNut) {
                    var accumulatedX = 0f
                    var accumulatedY = 0f
                    var lastAcceptedDirection = 0

                    detectDragGestures(
                        onDragStart = {
                            accumulatedX = 0f
                            accumulatedY = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()

                            accumulatedX += dragAmount.x
                            accumulatedY += dragAmount.y

                            val absX = abs(accumulatedX)
                            val absY = abs(accumulatedY)

                            val isHorizontalSwipe =
                                absX >= requiredSwipeDistancePx && absX > absY * 1.8f

                            if (!isHorizontalSwipe) {
                                return@detectDragGestures
                            }

                            val direction = if (accumulatedX > 0f) 1 else -1

                            val isCorrectDirection =
                                lastAcceptedDirection == 0 || direction != lastAcceptedDirection

                            if (isCorrectDirection) {
                                currentTurnProgress += 1
                                totalTurns += 1
                                lastAcceptedDirection = direction

                                if (currentTurnProgress >= turnsPerNut) {
                                    currentNut += 1
                                    currentTurnProgress = 0
                                    lastAcceptedDirection = 0
                                }
                            }

                            accumulatedX = 0f
                            accumulatedY = 0f
                        },
                        onDragEnd = {
                            accumulatedX = 0f
                            accumulatedY = 0f
                        },
                        onDragCancel = {
                            accumulatedX = 0f
                            accumulatedY = 0f
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            BoltWithRotatingNut(
                progress = currentTurnProgress,
                maxProgress = turnsPerNut
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Свайп вправо, потом влево. Один длинный свайп не считается за много.",
            color = Color(0xFFB0B0B0),
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            lineHeight = 21.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Всего мучений: $totalTurns",
            color = Color(0xFF777777),
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
    }
}
