package com.example.bullynggame.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

private const val BRAIN_TASK_COUNT = 5
private const val BRAIN_TASK_TIMER_SECONDS = 30

private enum class BrainStatus {
    PLAYING,
    PENALTY_SELECT,
    COMPLETED
}

private data class BrainTask(
    val id: Int,
    val question: String,
    val correctAnswer: String,
    val answers: List<String>,
    val timeLimitSeconds: Int
)

@Composable
fun BrainShooterLevelScreen(
    openedLevels: List<Int>,
    onPenaltyLevelSelected: (Int) -> Unit,
    onLevelCompleted: () -> Unit
) {
    var taskIndex by remember { mutableIntStateOf(0) }
    var currentTask by remember { mutableStateOf(generateBrainTask(0)) }
    var remainingSeconds by remember { mutableIntStateOf(currentTask.timeLimitSeconds) }
    var status by remember { mutableStateOf(BrainStatus.PLAYING) }
    var penaltyOptions by remember { mutableStateOf(emptyList<Int>()) }

    fun failTask() {
        penaltyOptions = randomPenaltyOptions(openedLevels)
        status = BrainStatus.PENALTY_SELECT
    }

    fun submitAnswer(answer: String) {
        if (status != BrainStatus.PLAYING) {
            return
        }

        if (answer != currentTask.correctAnswer) {
            failTask()
            return
        }

        if (taskIndex >= BRAIN_TASK_COUNT - 1) {
            status = BrainStatus.COMPLETED
            return
        }

        val nextTaskIndex = taskIndex + 1
        val nextTask = generateBrainTask(nextTaskIndex)
        taskIndex = nextTaskIndex
        currentTask = nextTask
        remainingSeconds = nextTask.timeLimitSeconds
    }

    LaunchedEffect(currentTask.id, status) {
        if (status != BrainStatus.PLAYING) {
            return@LaunchedEffect
        }

        remainingSeconds = currentTask.timeLimitSeconds

        while (remainingSeconds > 0 && status == BrainStatus.PLAYING) {
            delay(1000L)
            remainingSeconds -= 1
        }

        if (remainingSeconds <= 0 && status == BrainStatus.PLAYING) {
            failTask()
        }
    }

    AdaptiveScrollableScreen(
        backgroundColor = Color(0xFF101010),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) { isLandscape ->
        val screenInfo = LocalAdaptiveScreenInfo.current
        val landscapePanelWidth = if (screenInfo.isTablet) 420.dp else 300.dp

        if (isLandscape) {
            when (status) {
                BrainStatus.PLAYING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.width(landscapePanelWidth),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Уровень 6",
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Мозговой шутер",
                                color = Color(0xFFE0E0E0),
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Задача ${taskIndex + 1} / $BRAIN_TASK_COUNT",
                                color = Color(0xFFFFC107),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "Время: $remainingSeconds",
                                color = if (remainingSeconds <= 3) Color(0xFFE53935) else Color(0xFFB0B0B0),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = currentTask.question,
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                lineHeight = 28.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        color = Color(0xFF202020),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = Color(0xFF444444),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .padding(16.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.width(landscapePanelWidth),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            currentTask.answers.chunked(2).forEach { rowAnswers ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowAnswers.forEach { answer ->
                                        Button(
                                            onClick = { submitAnswer(answer) },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF2C2C2C),
                                                contentColor = Color.White
                                            )
                                        ) {
                                            Text(
                                                text = answer,
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    return@AdaptiveScrollableScreen
                }

                BrainStatus.PENALTY_SELECT -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.width(landscapePanelWidth),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Ошибка.",
                                color = Color(0xFFE53935),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Выбери уровень для перепрохождения. Пока он не пройден, уровень 6 закрыт.",
                                color = Color(0xFFE0E0E0),
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp
                            )
                        }

                        Column(
                            modifier = Modifier.width(landscapePanelWidth),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            penaltyOptions.forEach { level ->
                                Button(
                                    onClick = { onPenaltyLevelSelected(level) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFE53935),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text(
                                        text = "Перепройти уровень $level",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    return@AdaptiveScrollableScreen
                }

                BrainStatus.COMPLETED -> Unit
            }
        }

        Text(
            text = "Уровень 6",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Мозговой шутер",
            color = Color(0xFFE0E0E0),
            fontSize = 18.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        when (status) {
            BrainStatus.PLAYING -> {
                Text(
                    text = "Задача ${taskIndex + 1} / $BRAIN_TASK_COUNT",
                    color = Color(0xFFFFC107),
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Время: $remainingSeconds",
                    color = if (remainingSeconds <= 3) Color(0xFFE53935) else Color(0xFFB0B0B0),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = currentTask.question,
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 35.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = Color(0xFF202020),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = Color(0xFF444444),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(22.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    currentTask.answers.chunked(2).forEach { rowAnswers ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowAnswers.forEach { answer ->
                                Button(
                                    onClick = { submitAnswer(answer) },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF2C2C2C),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text(
                                        text = answer,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            BrainStatus.PENALTY_SELECT -> {
                Text(
                    text = "Ошибка.",
                    color = Color(0xFFE53935),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Выбери уровень, который нужно перепройти. Пока он не пройден, уровень 6 будет закрыт.",
                    color = Color(0xFFE0E0E0),
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                penaltyOptions.forEach { level ->
                    Button(
                        onClick = { onPenaltyLevelSelected(level) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE53935),
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "Перепройти уровень $level",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            BrainStatus.COMPLETED -> {
                Text(
                    text = "Все задачи решены.",
                    color = Color(0xFF4CAF50),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onLevelCompleted,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4CAF50),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Идти дальше",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun generateBrainTask(taskIndex: Int): BrainTask {
    val question: String
    val correctAnswer: Int

    when (taskIndex) {
        0 -> {
            val width = Random.nextInt(5, 12)
            val height = Random.nextInt(4, 10)
            question = "Прямоугольник: $width м × $height м\nПериметр?"
            correctAnswer = (width + height) * 2
        }

        1 -> {
            val canisters = Random.nextInt(3, 7)
            val litersPerCanister = Random.nextInt(4, 9)
            val usedLiters = Random.nextInt(5, 13)
            question = "$canisters канистр по $litersPerCanister л.\nПотратили $usedLiters л. Осталось?"
            correctAnswer = canisters * litersPerCanister - usedLiters
        }

        2 -> {
            val packs = Random.nextInt(3, 7)
            val itemsInPack = Random.nextInt(6, 13)
            val broken = Random.nextInt(4, 11)
            question = "$packs коробки по $itemsInPack штук.\n$broken сломались. Сколько целых?"
            correctAnswer = packs * itemsInPack - broken
        }

        3 -> {
            val ticketPrice = Random.nextInt(7, 15) * 10
            val people = Random.nextInt(3, 7)
            val discount = Random.nextInt(2, 6) * 10
            question = "$people билета по $ticketPrice.\nСкидка $discount. Итого?"
            correctAnswer = people * ticketPrice - discount
        }

        else -> {
            val bottleCount = Random.nextInt(4, 9)
            val bottleVolume = Random.nextInt(2, 5)
            val glasses = Random.nextInt(5, 11)
            val glassVolume = 2
            question = "$bottleCount бутылок по $bottleVolume л.\nРазлили $glasses стаканов по $glassVolume л. Осталось?"
            correctAnswer = bottleCount * bottleVolume - glasses * glassVolume
        }
    }

    return BrainTask(
        id = Random.nextInt(),
        question = question,
        correctAnswer = correctAnswer.toString(),
        answers = answerOptions(correctAnswer),
        timeLimitSeconds = BRAIN_TASK_TIMER_SECONDS
    )
}

private fun answerOptions(correctAnswer: Int): List<String> {
    val answers = mutableSetOf(correctAnswer)

    while (answers.size < 4) {
        val offset = Random.nextInt(-12, 13)

        if (offset != 0) {
            answers.add(correctAnswer + offset)
        }
    }

    return answers
        .map { it.toString() }
        .shuffled()
}

private fun randomPenaltyOptions(openedLevels: List<Int>): List<Int> {
    val availableLevels = openedLevels
        .filter { it in 1..5 }
        .distinct()

    if (availableLevels.size <= 2) {
        return availableLevels.ifEmpty { listOf(1) }
    }

    return availableLevels.shuffled().take(2)
}
