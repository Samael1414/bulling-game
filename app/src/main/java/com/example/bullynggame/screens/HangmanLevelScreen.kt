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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val HANGMAN_MAX_ERRORS = 6

private val HANGMAN_ALPHABET = listOf(
    'А', 'Б', 'В', 'Г', 'Д', 'Е',
    'Ё', 'Ж', 'З', 'И', 'Й', 'К',
    'Л', 'М', 'Н', 'О', 'П', 'Р',
    'С', 'Т', 'У', 'Ф', 'Х', 'Ц',
    'Ч', 'Ш', 'Щ', 'Ъ', 'Ы', 'Ь',
    'Э', 'Ю', 'Я'
)

private val HANGMAN_PUZZLES = listOf(
    HangmanPuzzle(
        question = "Я вот не понимаю: оно вроде движется, но как будто ничего не меняется… что тогда может быть нулевым?",
        answer = "УСКОРЕНИЕ"
    ),
    HangmanPuzzle(
        question = "А что там в машине делает так, что на повороте колёса не ссорятся между собой?",
        answer = "ДИФФЕРЕНЦИАЛ"
    ),
    HangmanPuzzle(
        question = "А как называется эта тяжёлая круглая фигня у двигателя, из-за которой он работает ровнее?",
        answer = "МАХОВИК"
    )
)

private data class HangmanPuzzle(
    val question: String,
    val answer: String
)

@Composable
fun HangmanLevelScreen(
    onLevelCompleted: () -> Unit
) {
    var puzzle by remember { mutableStateOf(HANGMAN_PUZZLES.random()) }
    var selectedLetters by remember { mutableStateOf(emptySet<Char>()) }

    val answerLetters = puzzle.answer.filter { it.isLetter() }.toSet()
    val missedLetters = selectedLetters.filter { it !in answerLetters }
    val isCompleted = puzzle.answer.all { !it.isLetter() || it in selectedLetters }
    val isFailed = missedLetters.size >= HANGMAN_MAX_ERRORS
    val maskedAnswer = puzzle.answer.map { letter ->
        if (!letter.isLetter() || letter in selectedLetters) {
            letter.toString()
        } else {
            "_"
        }
    }.joinToString(separator = " ")

    fun resetGame() {
        puzzle = HANGMAN_PUZZLES.random()
        selectedLetters = emptySet()
    }

    AdaptiveScrollableScreen(
        backgroundColor = Color(0xFF101010),
        contentPadding = PaddingValues(start = 16.dp, top = 58.dp, end = 16.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) { isLandscape ->
        val screenInfo = LocalAdaptiveScreenInfo.current
        val hangmanPreviewHeight = if (screenInfo.isTablet) {
            (screenInfo.maxHeight * 0.20f).coerceIn(150.dp, 230.dp)
        } else {
            118.dp
        }
        val letterButtonHeight = if (screenInfo.isTablet) 46.dp else 38.dp
        val landscapePanelWidth = if (screenInfo.isTablet) 440.dp else 280.dp

        if (isLandscape) {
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
                        text = "Уровень 7 · Виселица",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = puzzle.question,
                        color = Color(0xFFE0E0E0),
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = maskedAnswer,
                        color = Color(0xFFFFC107),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        lineHeight = 28.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF202020), RoundedCornerShape(14.dp))
                            .border(1.dp, Color(0xFF444444), RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Ошибки: ${missedLetters.size} / $HANGMAN_MAX_ERRORS",
                        color = if (missedLetters.size >= HANGMAN_MAX_ERRORS - 2) {
                            Color(0xFFE53935)
                        } else {
                            Color(0xFFB0B0B0)
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(hangmanPreviewHeight)
                            .background(Color(0xFF151515), RoundedCornerShape(14.dp))
                            .border(1.dp, Color(0xFF3D3D3D), RoundedCornerShape(14.dp))
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawHangman(missedLetters.size)
                        }
                    }
                }

                Column(
                    modifier = Modifier.width(landscapePanelWidth),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    when {
                        isCompleted -> {
                            Text(
                                text = "Слово угадано.",
                                color = Color(0xFF4CAF50),
                                fontSize = 18.sp,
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
                                Text(
                                    text = "Идти дальше",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        isFailed -> {
                            Text(
                                text = "Не получилось. Попробуй ещё раз.",
                                color = Color(0xFFE53935),
                                fontSize = 18.sp,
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
                                Text(
                                    text = "Заново",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        else -> {
                            LetterGrid(
                                selectedLetters = selectedLetters,
                                answerLetters = answerLetters,
                                buttonHeight = letterButtonHeight,
                                onLetterClick = { letter ->
                                    selectedLetters = selectedLetters + letter
                                }
                            )

                            if (missedLetters.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "Нет в слове: ${missedLetters.joinToString(" ")}",
                                    color = Color(0xFFE53935),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            return@AdaptiveScrollableScreen
        }

        Text(
            text = "Уровень 7 · Виселица",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = puzzle.question,
            color = Color(0xFFE0E0E0),
            fontSize = 17.sp,
            textAlign = TextAlign.Center,
            lineHeight = 23.sp,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = maskedAnswer,
            color = Color(0xFFFFC107),
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = 36.sp,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF202020), RoundedCornerShape(14.dp))
                .border(1.dp, Color(0xFF444444), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 16.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Ошибки: ${missedLetters.size} / $HANGMAN_MAX_ERRORS",
            color = if (missedLetters.size >= HANGMAN_MAX_ERRORS - 2) {
                Color(0xFFE53935)
            } else {
                Color(0xFFB0B0B0)
            },
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .background(Color(0xFF151515), RoundedCornerShape(14.dp))
                .border(1.dp, Color(0xFF3D3D3D), RoundedCornerShape(14.dp))
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawHangman(missedLetters.size)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when {
            isCompleted -> {
                Text(
                    text = "Слово угадано.",
                    color = Color(0xFF4CAF50),
                    fontSize = 18.sp,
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
                    Text(
                        text = "Идти дальше",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            isFailed -> {
                Text(
                    text = "Не получилось. Попробуй ещё раз.",
                    color = Color(0xFFE53935),
                    fontSize = 18.sp,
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
                    Text(
                        text = "Заново",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            else -> {
                LetterGrid(
                    selectedLetters = selectedLetters,
                    answerLetters = answerLetters,
                    onLetterClick = { letter ->
                        selectedLetters = selectedLetters + letter
                    }
                )

                if (missedLetters.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Нет в слове: ${missedLetters.joinToString(" ")}",
                        color = Color(0xFFE53935),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun LetterGrid(
    selectedLetters: Set<Char>,
    answerLetters: Set<Char>,
    buttonHeight: Dp = 38.dp,
    onLetterClick: (Char) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        HANGMAN_ALPHABET.chunked(6).forEach { rowLetters ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowLetters.forEach { letter ->
                    val isSelected = letter in selectedLetters
                    val isCorrect = letter in answerLetters

                    LetterButton(
                        letter = letter,
                        isSelected = isSelected,
                        isCorrect = isCorrect,
                        onClick = { onLetterClick(letter) },
                        modifier = Modifier
                            .weight(1f)
                            .height(buttonHeight)
                    )
                }

                repeat(6 - rowLetters.size) {
                    Spacer(
                        modifier = Modifier
                            .weight(1f)
                            .height(buttonHeight)
                    )
                }
            }
        }
    }
}

@Composable
private fun LetterButton(
    letter: Char,
    isSelected: Boolean,
    isCorrect: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor = when {
        !isSelected -> Color(0xFF2C2C2C)
        isCorrect -> Color(0xFF2E7D32)
        else -> Color(0xFF7F1D1D)
    }

    val borderColor = when {
        !isSelected -> Color(0xFF555555)
        isCorrect -> Color(0xFF66BB6A)
        else -> Color(0xFFE53935)
    }

    Box(
        modifier = modifier
            .background(backgroundColor, RoundedCornerShape(8.dp))
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(enabled = !isSelected) {
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter.toString(),
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHangman(errors: Int) {
    val lineColor = Color(0xFFE0E0E0)
    val dangerColor = Color(0xFFE53935)
    val stroke = 8f
    val w = size.width
    val h = size.height

    fun drawPartLine(start: Offset, end: Offset, color: Color = lineColor) {
        drawLine(
            color = color,
            start = start,
            end = end,
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }

    if (errors >= 1) {
        drawPartLine(Offset(w * 0.16f, h * 0.88f), Offset(w * 0.58f, h * 0.88f))
        drawPartLine(Offset(w * 0.28f, h * 0.88f), Offset(w * 0.28f, h * 0.12f))
    }

    if (errors >= 2) {
        drawPartLine(Offset(w * 0.28f, h * 0.12f), Offset(w * 0.66f, h * 0.12f))
        drawPartLine(Offset(w * 0.66f, h * 0.12f), Offset(w * 0.66f, h * 0.25f))
    }

    if (errors >= 3) {
        drawCircle(
            color = dangerColor,
            radius = h * 0.085f,
            center = Offset(w * 0.66f, h * 0.34f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
        )
    }

    if (errors >= 4) {
        drawPartLine(
            start = Offset(w * 0.66f, h * 0.43f),
            end = Offset(w * 0.66f, h * 0.62f),
            color = dangerColor
        )
    }

    if (errors >= 5) {
        drawPartLine(
            start = Offset(w * 0.66f, h * 0.48f),
            end = Offset(w * 0.55f, h * 0.56f),
            color = dangerColor
        )
        drawPartLine(
            start = Offset(w * 0.66f, h * 0.48f),
            end = Offset(w * 0.77f, h * 0.56f),
            color = dangerColor
        )
    }

    if (errors >= 6) {
        drawPartLine(
            start = Offset(w * 0.66f, h * 0.62f),
            end = Offset(w * 0.56f, h * 0.76f),
            color = dangerColor
        )
        drawPartLine(
            start = Offset(w * 0.66f, h * 0.62f),
            end = Offset(w * 0.76f, h * 0.76f),
            color = dangerColor
        )
    }
}
