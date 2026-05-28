package com.example.bullynggame.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun StartScreen(
    unlockedLevel: Int,
    lastLevel: Int,
    brainReplayLevel: Int,
    onContinueClick: () -> Unit,
    onLevelClick: (Int) -> Unit,
    onResetProgressClick: () -> Unit
) {
    var showSettings by remember { mutableStateOf(false) }
    var soundEnabled by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1B1B1F),
                        Color(0xFF3A1F1F),
                        Color(0xFF101010)
                    )
                )
            )
    ) {
        IconButton(
            onClick = { showSettings = true },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 16.dp, end = 16.dp)
                .size(48.dp)
                .background(
                    color = Color(0xFF242424),
                    shape = RoundedCornerShape(24.dp)
                )
                .border(
                    width = 1.dp,
                    color = Color(0xFF444444),
                    shape = RoundedCornerShape(24.dp)
                )
        ) {
            Text(
                text = "⚙",
                color = Color.White,
                fontSize = 24.sp,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(start = 24.dp, top = 62.dp, end = 24.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Подарок для Витька",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Чтобы получить подарок, придётся немного пострадать.",
                color = Color(0xFFE0E0E0),
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                lineHeight = 21.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onContinueClick,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE53935),
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Продолжить: уровень $lastLevel",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Уровни",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LevelMenuItem(
                    level = 1,
                    title = "Ящик с гайками",
                    description = "Открути всё, что прикручено.",
                    isUnlocked = true,
                    isCurrent = lastLevel == 1,
                    onClick = {
                        onLevelClick(1)
                    }
                )

                LevelMenuItem(
                    level = 2,
                    title = "Змейка страдания",
                    description = "20 яблок. И никаких гарантий.",
                    isUnlocked = unlockedLevel >= 2,
                    isCurrent = lastLevel == 2,
                    onClick = {
                        onLevelClick(2)
                    }
                )

                LevelMenuItem(
                    level = 3,
                    title = "Прыжки отчаяния",
                    description = "Прыгай выше. Падать не рекомендуется.",
                    isUnlocked = unlockedLevel >= 3,
                    isCurrent = lastLevel == 3,
                    onClick = {
                        onLevelClick(3)
                    }
                )

                LevelMenuItem(
                    level = 4,
                    title = "Ударь хомяка",
                    description = "20 попаданий. Бомбы лучше не трогать.",
                    isUnlocked = unlockedLevel >= 4,
                    isCurrent = lastLevel == 4,
                    onClick = {
                        onLevelClick(4)
                    }
                )

                LevelMenuItem(
                    level = 5,
                    title = "Сапёр",
                    description = "Просто сапер.",
                    isUnlocked = unlockedLevel >= 5,
                    isCurrent = lastLevel == 5,
                    onClick = {
                        onLevelClick(5)
                    }
                )

                LevelMenuItem(
                    level = 6,
                    title = "Мозговой шутер",
                    description = if (brainReplayLevel > 0) {
                        "Сначала перепройди уровень $brainReplayLevel."
                    } else {
                        "5 быстрых задач. Ошибка закрывает уровень."
                    },
                    isUnlocked = unlockedLevel >= 6 && brainReplayLevel == 0,
                    isCurrent = lastLevel == 6,
                    onClick = {
                        onLevelClick(6)
                    }
                )

                LevelMenuItem(
                    level = 7,
                    title = "Виселица",
                    description = "Угадай слово по вопросу.",
                    isUnlocked = unlockedLevel >= 7,
                    isCurrent = lastLevel == 7,
                    onClick = {
                        onLevelClick(7)
                    }
                )

                LevelMenuItem(
                    level = 8,
                    title = "Galaga",
                    description = "Отбей все волны космических жуков.",
                    isUnlocked = unlockedLevel >= 8,
                    isCurrent = lastLevel == 8,
                    onClick = {
                        onLevelClick(8)
                    }
                )

                LevelMenuItem(
                    level = 9,
                    title = "Цветовая память",
                    description = "Повтори последовательность цветов.",
                    isUnlocked = unlockedLevel >= 9,
                    isCurrent = lastLevel == 9,
                    onClick = {
                        onLevelClick(9)
                    }
                )

                LevelMenuItem(
                    level = 10,
                    title = "Соедини провода",
                    description = "Замкни схему и зажги лампочку.",
                    isUnlocked = unlockedLevel >= 10,
                    isCurrent = lastLevel == 10,
                    onClick = {
                        onLevelClick(10)
                    }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onResetProgressClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2C2C2C),
                    contentColor = Color(0xFFE0E0E0)
                )
            ) {
                Text(
                    text = "Сбросить прогресс",
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        if (showSettings) {
            SettingsDialog(
                soundEnabled = soundEnabled,
                onSoundEnabledChange = { soundEnabled = it },
                onClose = { showSettings = false }
            )
        }
    }
}

@Composable
private fun SettingsDialog(
    soundEnabled: Boolean,
    onSoundEnabledChange: (Boolean) -> Unit,
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = Color(0xFF202020),
                    shape = RoundedCornerShape(18.dp)
                )
                .border(
                    width = 1.dp,
                    color = Color(0xFF444444),
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Настройки",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Звук",
                    color = Color(0xFFE0E0E0),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Switch(
                    checked = soundEnabled,
                    onCheckedChange = onSoundEnabledChange
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onClose,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE53935),
                    contentColor = Color.White
                )
            ) {
                Text(text = "Закрыть")
            }
        }
    }
}

@Composable
private fun LevelMenuItem(
    level: Int,
    title: String,
    description: String,
    isUnlocked: Boolean,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = when {
        !isUnlocked -> Color(0xFF202020)
        isCurrent -> Color(0xFF3A2A1A)
        else -> Color(0xFF242424)
    }

    val borderColor = when {
        !isUnlocked -> Color(0xFF333333)
        isCurrent -> Color(0xFFFFC107)
        else -> Color(0xFF444444)
    }

    val titleColor = if (isUnlocked) Color.White else Color(0xFF777777)
    val descriptionColor = if (isUnlocked) Color(0xFFBDBDBD) else Color(0xFF666666)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = backgroundColor,
                shape = RoundedCornerShape(18.dp)
            )
            .border(
                width = 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(enabled = isUnlocked) {
                onClick()
            }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (isUnlocked) "$level" else "🔒",
            color = if (isUnlocked) Color(0xFFFFC107) else Color(0xFF777777),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(end = 16.dp)
        )

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                color = titleColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = description,
                color = descriptionColor,
                fontSize = 14.sp,
                lineHeight = 18.sp
            )
        }

        if (isCurrent && isUnlocked) {
            Text(
                text = "текущий",
                color = Color(0xFFFFC107),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
