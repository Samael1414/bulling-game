package com.example.bullynggame

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bullynggame.navigation.GameScreen
import com.example.bullynggame.progress.GameProgressRepository
import com.example.bullynggame.screens.BrainShooterLevelScreen
import com.example.bullynggame.screens.DoodleJumpLevelScreen
import com.example.bullynggame.screens.GalagaLevelScreen
import com.example.bullynggame.screens.HamsterLevelScreen
import com.example.bullynggame.screens.HangmanLevelScreen
import com.example.bullynggame.screens.MemorySequenceLevelScreen
import com.example.bullynggame.screens.MinesweeperLevelScreen
import com.example.bullynggame.screens.NutsLevelScreen
import com.example.bullynggame.screens.SnakeLevelScreen
import com.example.bullynggame.screens.StartScreen
import com.example.bullynggame.screens.WireConnectLevelScreen
import com.example.bullynggame.ui.theme.BullyngGameTheme

private const val MAX_GAME_LEVEL = 10

// Для теста true открывает все уровни сразу.
// Потом поставь false, и уровни снова будут открываться только после прохождения предыдущих.
private const val UNLOCK_ALL_LEVELS_FOR_TESTING = true

// Для теста true отключает блокировку 6 уровня после ошибки.
// Потом поставь false, и ошибка в 6 уровне снова будет требовать перепройти выбранный уровень.
private const val DISABLE_BRAIN_LEVEL_LOCK_FOR_TESTING = true

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val progressRepository = GameProgressRepository(this)

        setContent {
            BullyngGameTheme {
                var unlockedLevel by rememberSaveable {
                    mutableStateOf(progressRepository.getUnlockedLevel())
                }

                var lastLevel by rememberSaveable {
                    mutableStateOf(progressRepository.getLastLevel())
                }

                var brainReplayLevel by rememberSaveable {
                    mutableStateOf(progressRepository.getBrainReplayLevel())
                }

                var activeBrainReplayLevel by rememberSaveable {
                    mutableStateOf(progressRepository.getBrainReplayLevel())
                }

                var currentScreen by rememberSaveable {
                    mutableStateOf(GameScreen.MENU)
                }

                fun refreshProgress() {
                    unlockedLevel = progressRepository.getUnlockedLevel()
                    lastLevel = progressRepository.getLastLevel()
                    brainReplayLevel = progressRepository.getBrainReplayLevel()
                }

                fun openedPenaltyLevels(): List<Int> {
                    val availableUnlockedLevel = if (UNLOCK_ALL_LEVELS_FOR_TESTING) {
                        MAX_GAME_LEVEL
                    } else {
                        unlockedLevel
                    }

                    return (1..minOf(5, availableUnlockedLevel)).toList()
                }

                fun exitToMenu() {
                    if (DISABLE_BRAIN_LEVEL_LOCK_FOR_TESTING) {
                        activeBrainReplayLevel = 0
                        progressRepository.clearBrainReplayLevel()
                    }

                    refreshProgress()
                    currentScreen = GameScreen.MENU
                }

                fun completeBrainReplayIfNeeded(completedLevel: Int): Boolean {
                    val requiredReplayLevel = activeBrainReplayLevel.takeIf { it > 0 }
                        ?: if (DISABLE_BRAIN_LEVEL_LOCK_FOR_TESTING) {
                            0
                        } else {
                            brainReplayLevel
                        }

                    if (requiredReplayLevel != completedLevel) {
                        return false
                    }

                    progressRepository.clearBrainReplayLevel()
                    progressRepository.saveLastLevel(6)
                    activeBrainReplayLevel = 0
                    refreshProgress()

                    brainReplayLevel = 0
                    lastLevel = 6
                    currentScreen = GameScreen.BRAIN_LEVEL

                    return true
                }

                fun openLevel(level: Int) {
                    refreshProgress()

                    val availableUnlockedLevel = if (UNLOCK_ALL_LEVELS_FOR_TESTING) {
                        MAX_GAME_LEVEL
                    } else {
                        unlockedLevel
                    }

                    if (level > availableUnlockedLevel ||
                        (
                                level == 6 &&
                                        brainReplayLevel > 0 &&
                                        !DISABLE_BRAIN_LEVEL_LOCK_FOR_TESTING
                                )
                    ) {
                        currentScreen = GameScreen.MENU
                        return
                    }

                    progressRepository.saveLastLevel(level)

                    if (UNLOCK_ALL_LEVELS_FOR_TESTING) {
                        lastLevel = level.coerceIn(1, MAX_GAME_LEVEL)
                    } else {
                        refreshProgress()
                    }

                    currentScreen = when (level) {
                        1 -> GameScreen.NUTS_LEVEL
                        2 -> GameScreen.SNAKE_LEVEL
                        3 -> GameScreen.DOODLE_LEVEL
                        4 -> GameScreen.HAMSTER_LEVEL
                        5 -> GameScreen.MINESWEEPER_LEVEL
                        6 -> GameScreen.BRAIN_LEVEL
                        7 -> GameScreen.HANGMAN_LEVEL
                        8 -> GameScreen.GALAGA_LEVEL
                        9 -> GameScreen.MEMORY_SEQUENCE_LEVEL
                        10 -> GameScreen.WIRE_CONNECT_LEVEL
                        else -> GameScreen.MENU
                    }
                }

                when (currentScreen) {
                    GameScreen.MENU -> {
                        StartScreen(
                            unlockedLevel = if (UNLOCK_ALL_LEVELS_FOR_TESTING) {
                                MAX_GAME_LEVEL
                            } else {
                                unlockedLevel
                            },
                            lastLevel = lastLevel.coerceIn(1, MAX_GAME_LEVEL),
                            brainReplayLevel = if (DISABLE_BRAIN_LEVEL_LOCK_FOR_TESTING) {
                                0
                            } else {
                                brainReplayLevel
                            },
                            onContinueClick = {
                                openLevel(lastLevel.coerceIn(1, MAX_GAME_LEVEL))
                            },
                            onLevelClick = { level ->
                                openLevel(level)
                            },
                            onResetProgressClick = {
                                progressRepository.resetProgress()
                                activeBrainReplayLevel = 0
                                refreshProgress()
                                if (UNLOCK_ALL_LEVELS_FOR_TESTING) {
                                    lastLevel = 1
                                }
                                currentScreen = GameScreen.MENU
                            }
                        )
                    }

                    GameScreen.NUTS_LEVEL -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            NutsLevelScreen(
                                onLevelCompleted = {
                                    progressRepository.unlockLevel(2)

                                    if (!completeBrainReplayIfNeeded(1)) {
                                        progressRepository.saveLastLevel(2)
                                        refreshProgress()
                                        currentScreen = GameScreen.SNAKE_LEVEL
                                    }
                                }
                            )

                            LevelExitButton(
                                onClick = { exitToMenu() },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                            )
                        }
                    }

                    GameScreen.SNAKE_LEVEL -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            SnakeLevelScreen(
                                onLevelCompleted = {
                                    progressRepository.unlockLevel(3)

                                    if (!completeBrainReplayIfNeeded(2)) {
                                        progressRepository.saveLastLevel(3)
                                        refreshProgress()
                                        currentScreen = GameScreen.DOODLE_LEVEL
                                    }
                                }
                            )

                            LevelExitButton(
                                onClick = { exitToMenu() },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                            )
                        }
                    }

                    GameScreen.DOODLE_LEVEL -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            DoodleJumpLevelScreen(
                                onLevelCompleted = {
                                    progressRepository.unlockLevel(4)

                                    if (!completeBrainReplayIfNeeded(3)) {
                                        progressRepository.saveLastLevel(4)
                                        refreshProgress()
                                        currentScreen = GameScreen.HAMSTER_LEVEL
                                    }
                                }
                            )

                            LevelExitButton(
                                onClick = { exitToMenu() },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                            )
                        }
                    }

                    GameScreen.HAMSTER_LEVEL -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            HamsterLevelScreen(
                                onLevelCompleted = {
                                    progressRepository.unlockLevel(5)

                                    if (!completeBrainReplayIfNeeded(4)) {
                                        progressRepository.saveLastLevel(5)
                                        refreshProgress()
                                        currentScreen = GameScreen.MINESWEEPER_LEVEL
                                    }
                                }
                            )

                            LevelExitButton(
                                onClick = { exitToMenu() },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                            )
                        }
                    }

                    GameScreen.MINESWEEPER_LEVEL -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            MinesweeperLevelScreen(
                                onLevelCompleted = {
                                    progressRepository.unlockLevel(6)

                                    if (!completeBrainReplayIfNeeded(5)) {
                                        progressRepository.saveLastLevel(6)
                                        refreshProgress()
                                        currentScreen = GameScreen.BRAIN_LEVEL
                                    }
                                }
                            )

                            LevelExitButton(
                                onClick = { exitToMenu() },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                            )
                        }
                    }

                    GameScreen.BRAIN_LEVEL -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            BrainShooterLevelScreen(
                                openedLevels = openedPenaltyLevels(),
                                onPenaltyLevelSelected = { level ->
                                    activeBrainReplayLevel = level

                                    if (DISABLE_BRAIN_LEVEL_LOCK_FOR_TESTING) {
                                        progressRepository.clearBrainReplayLevel()
                                        brainReplayLevel = 0
                                    } else {
                                        progressRepository.saveBrainReplayLevel(level)
                                        refreshProgress()
                                    }

                                    openLevel(level)
                                },
                                onLevelCompleted = {
                                    progressRepository.clearBrainReplayLevel()
                                    activeBrainReplayLevel = 0
                                    brainReplayLevel = 0
                                    progressRepository.unlockLevel(7)
                                    progressRepository.saveLastLevel(7)
                                    refreshProgress()
                                    currentScreen = GameScreen.HANGMAN_LEVEL
                                }
                            )

                            LevelExitButton(
                                onClick = { exitToMenu() },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                            )
                        }
                    }

                    GameScreen.HANGMAN_LEVEL -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            HangmanLevelScreen(
                                onLevelCompleted = {
                                    progressRepository.unlockLevel(8)
                                    progressRepository.saveLastLevel(8)
                                    refreshProgress()
                                    currentScreen = GameScreen.GALAGA_LEVEL
                                }
                            )

                            LevelExitButton(
                                onClick = { exitToMenu() },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                            )
                        }
                    }

                    GameScreen.GALAGA_LEVEL -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            GalagaLevelScreen(
                                onLevelCompleted = {
                                    progressRepository.unlockLevel(9)
                                    progressRepository.saveLastLevel(9)
                                    refreshProgress()
                                    currentScreen = GameScreen.MEMORY_SEQUENCE_LEVEL
                                }
                            )

                            LevelExitButton(
                                onClick = { exitToMenu() },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                            )
                        }
                    }

                    GameScreen.MEMORY_SEQUENCE_LEVEL -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            MemorySequenceLevelScreen(
                                onLevelCompleted = {
                                    progressRepository.unlockLevel(10)
                                    progressRepository.saveLastLevel(10)
                                    refreshProgress()
                                    currentScreen = GameScreen.WIRE_CONNECT_LEVEL
                                }
                            )

                            LevelExitButton(
                                onClick = { exitToMenu() },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                            )
                        }
                    }

                    GameScreen.WIRE_CONNECT_LEVEL -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            WireConnectLevelScreen(
                                onLevelCompleted = {
                                    progressRepository.saveLastLevel(10)
                                    refreshProgress()
                                    currentScreen = GameScreen.FINISH
                                }
                            )

                            LevelExitButton(
                                onClick = { exitToMenu() },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                            )
                        }
                    }

                    GameScreen.FINISH -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF101010)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Пока всё. Дальше будет следующий уровень.",
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelExitButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xCC202020),
            contentColor = Color.White
        )
    ) {
        Text(
            text = "Меню",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
