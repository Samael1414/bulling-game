package com.example.bullynggame.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import kotlin.random.Random

private const val FIELD_WIDTH = 16
private const val FIELD_HEIGHT = 16
private const val CELL_COUNT = FIELD_WIDTH * FIELD_HEIGHT
private const val MINE_COUNT = 40
private val MINE_CELL_SPACING = 1.dp

private enum class MinesweeperStatus {
    PLAYING,
    FAILED,
    COMPLETED
}

private data class MineCell(
    val hasMine: Boolean = false,
    val adjacentMines: Int = 0,
    val isRevealed: Boolean = false,
    val isFlagged: Boolean = false
)

@Composable
fun MinesweeperLevelScreen(
    onLevelCompleted: () -> Unit
) {
    var board by remember { mutableStateOf(emptyBoard()) }
    var status by remember { mutableStateOf(MinesweeperStatus.PLAYING) }
    var isFlagMode by remember { mutableStateOf(false) }
    var isFirstMove by remember { mutableStateOf(true) }
    var selectedCellIndex by remember { mutableIntStateOf(0) }

    fun neighbors(index: Int): List<Int> {
        val row = index / FIELD_WIDTH
        val column = index % FIELD_WIDTH
        val result = mutableListOf<Int>()

        for (rowOffset in -1..1) {
            for (columnOffset in -1..1) {
                if (rowOffset == 0 && columnOffset == 0) {
                    continue
                }

                val nextRow = row + rowOffset
                val nextColumn = column + columnOffset

                if (nextRow in 0 until FIELD_HEIGHT && nextColumn in 0 until FIELD_WIDTH) {
                    result.add(nextRow * FIELD_WIDTH + nextColumn)
                }
            }
        }

        return result
    }

    fun createBoard(safeIndex: Int): List<MineCell> {
        val safeCells = (neighbors(safeIndex) + safeIndex).toSet()
        val mines = mutableSetOf<Int>()

        while (mines.size < MINE_COUNT) {
            val candidate = Random.nextInt(0, CELL_COUNT)

            if (candidate !in safeCells) {
                mines.add(candidate)
            }
        }

        return List(CELL_COUNT) { index ->
            MineCell(
                hasMine = index in mines,
                adjacentMines = neighbors(index).count { it in mines }
            )
        }
    }

    fun revealCells(startIndex: Int, currentBoard: List<MineCell>): List<MineCell> {
        val nextBoard = currentBoard.toMutableList()
        val queue = ArrayDeque<Int>()
        queue.add(startIndex)

        while (queue.isNotEmpty()) {
            val index = queue.removeFirst()
            val cell = nextBoard[index]

            if (cell.isRevealed || cell.isFlagged) {
                continue
            }

            nextBoard[index] = cell.copy(isRevealed = true)

            if (!cell.hasMine && cell.adjacentMines == 0) {
                neighbors(index).forEach { neighborIndex ->
                    val neighbor = nextBoard[neighborIndex]

                    if (!neighbor.isRevealed && !neighbor.isFlagged) {
                        queue.add(neighborIndex)
                    }
                }
            }
        }

        return nextBoard
    }

    fun didWin(currentBoard: List<MineCell>): Boolean {
        return currentBoard.count { it.isRevealed && !it.hasMine } == CELL_COUNT - MINE_COUNT
    }

    fun resetGame() {
        board = emptyBoard()
        status = MinesweeperStatus.PLAYING
        isFlagMode = false
        isFirstMove = true
        selectedCellIndex = 0
    }

    fun toggleFlag(index: Int) {
        val cell = board[index]

        if (status != MinesweeperStatus.PLAYING || cell.isRevealed || isFirstMove) {
            return
        }

        board = board.toMutableList().also { nextBoard ->
            nextBoard[index] = cell.copy(isFlagged = !cell.isFlagged)
        }
    }

    fun revealCell(index: Int) {
        var currentBoard = board
        val currentCell = currentBoard[index]

        if (status != MinesweeperStatus.PLAYING ||
            currentCell.isRevealed ||
            currentCell.isFlagged
        ) {
            return
        }

        if (isFirstMove) {
            currentBoard = createBoard(index)
            isFirstMove = false
        }

        val selectedCell = currentBoard[index]

        if (selectedCell.hasMine) {
            board = currentBoard.map { cell ->
                if (cell.hasMine) cell.copy(isRevealed = true) else cell
            }
            status = MinesweeperStatus.FAILED
            return
        }

        val nextBoard = revealCells(index, currentBoard)
        board = if (didWin(nextBoard)) {
            status = MinesweeperStatus.COMPLETED
            nextBoard.map { cell ->
                if (cell.hasMine) cell.copy(isFlagged = true) else cell
            }
        } else {
            nextBoard
        }
    }

    fun moveSelection(rowOffset: Int, columnOffset: Int) {
        if (status != MinesweeperStatus.PLAYING) {
            return
        }

        val row = selectedCellIndex / FIELD_WIDTH
        val column = selectedCellIndex % FIELD_WIDTH
        val nextRow = (row + rowOffset).coerceIn(0, FIELD_HEIGHT - 1)
        val nextColumn = (column + columnOffset).coerceIn(0, FIELD_WIDTH - 1)

        selectedCellIndex = nextRow * FIELD_WIDTH + nextColumn
    }

    fun selectCurrentCell() {
        if (isFlagMode) {
            toggleFlag(selectedCellIndex)
        } else {
            revealCell(selectedCellIndex)
        }
    }

    val remainingMines = (MINE_COUNT - board.count { it.isFlagged }).coerceAtLeast(0)

    AdaptiveScrollableScreen(
        backgroundColor = Color(0xFF101010),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) { isLandscape ->
        val screenInfo = LocalAdaptiveScreenInfo.current
        val landscapeBoardSize = if (screenInfo.isTablet) {
            (screenInfo.maxHeight * 0.68f).coerceIn(460.dp, 620.dp)
        } else {
            300.dp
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
                        text = "Уровень 5 · Сапёр",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Мины: $remainingMines / $MINE_COUNT",
                        color = Color(0xFFFFC107),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { isFlagMode = !isFlagMode },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFlagMode) Color(0xFFFFC107) else Color(0xFF2C2C2C),
                                contentColor = if (isFlagMode) Color.Black else Color.White
                            )
                        ) {
                            Text(
                                text = if (isFlagMode) "Флажок" else "Открыть",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = { resetGame() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2C2C2C),
                                contentColor = Color.White
                            )
                        ) {
                            Text(text = "Заново", fontSize = 14.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    MinesweeperControls(
                        isFlagMode = isFlagMode,
                        canPlay = status == MinesweeperStatus.PLAYING,
                        onMoveUp = { moveSelection(rowOffset = -1, columnOffset = 0) },
                        onMoveLeft = { moveSelection(rowOffset = 0, columnOffset = -1) },
                        onMoveRight = { moveSelection(rowOffset = 0, columnOffset = 1) },
                        onMoveDown = { moveSelection(rowOffset = 1, columnOffset = 0) },
                        onSelect = { selectCurrentCell() }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    MinesweeperStatusText(
                        status = status,
                        onLevelCompleted = onLevelCompleted
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                MinesweeperBoard(
                    board = board,
                    selectedCellIndex = selectedCellIndex,
                    modifier = Modifier.size(landscapeBoardSize),
                    onTap = { index ->
                        selectedCellIndex = index

                        if (isFlagMode) {
                            toggleFlag(index)
                        } else {
                            revealCell(index)
                        }
                    },
                    onLongPress = { index ->
                        selectedCellIndex = index
                        toggleFlag(index)
                    }
                )
            }

            return@AdaptiveScrollableScreen
        }

        Text(
            text = "Уровень 5 · Сапёр",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Мины: $remainingMines / $MINE_COUNT",
            color = Color(0xFFFFC107),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { isFlagMode = !isFlagMode },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFlagMode) Color(0xFFFFC107) else Color(0xFF2C2C2C),
                    contentColor = if (isFlagMode) Color.Black else Color.White
                )
            ) {
                Text(
                    text = if (isFlagMode) "Флажок" else "Открыть",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = { resetGame() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2C2C2C),
                    contentColor = Color.White
                )
            ) {
                Text(text = "Заново", fontSize = 14.sp)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        MinesweeperControls(
            isFlagMode = isFlagMode,
            canPlay = status == MinesweeperStatus.PLAYING,
            onMoveUp = { moveSelection(rowOffset = -1, columnOffset = 0) },
            onMoveLeft = { moveSelection(rowOffset = 0, columnOffset = -1) },
            onMoveRight = { moveSelection(rowOffset = 0, columnOffset = 1) },
            onMoveDown = { moveSelection(rowOffset = 1, columnOffset = 0) },
            onSelect = { selectCurrentCell() }
        )

        Spacer(modifier = Modifier.height(8.dp))

        MinesweeperBoard(
            board = board,
            selectedCellIndex = selectedCellIndex,
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .aspectRatio(1f),
            onTap = { index ->
                selectedCellIndex = index

                if (isFlagMode) {
                    toggleFlag(index)
                } else {
                    revealCell(index)
                }
            },
            onLongPress = { index ->
                selectedCellIndex = index
                toggleFlag(index)
            }
        )

        Spacer(modifier = Modifier.height(10.dp))

        MinesweeperStatusText(
            status = status,
            onLevelCompleted = onLevelCompleted
        )
    }
}

@Composable
private fun MinesweeperBoard(
    board: List<MineCell>,
    selectedCellIndex: Int,
    modifier: Modifier = Modifier,
    onTap: (Int) -> Unit,
    onLongPress: (Int) -> Unit
) {
    Column(
        modifier = modifier
            .background(Color(0xFF151A1D), RoundedCornerShape(8.dp))
            .border(2.dp, Color(0xFF455A64), RoundedCornerShape(8.dp))
            .padding(3.dp),
        verticalArrangement = Arrangement.spacedBy(MINE_CELL_SPACING)
    ) {
        for (row in 0 until FIELD_HEIGHT) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MINE_CELL_SPACING)
            ) {
                for (column in 0 until FIELD_WIDTH) {
                    val index = row * FIELD_WIDTH + column

                    MinesweeperCell(
                        cell = board[index],
                        isSelected = index == selectedCellIndex,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        onTap = { onTap(index) },
                        onLongPress = { onLongPress(index) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MinesweeperStatusText(
    status: MinesweeperStatus,
    onLevelCompleted: () -> Unit
) {
    when (status) {
        MinesweeperStatus.PLAYING -> {
            Text(
                text = "Долгий тап ставит флажок.",
                color = Color(0xFFB0B0B0),
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }

        MinesweeperStatus.FAILED -> {
            Text(
                text = "Мина взорвалась.",
                color = Color(0xFFE53935),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }

        MinesweeperStatus.COMPLETED -> {
            Text(
                text = "Поле очищено.",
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

@Composable
private fun MinesweeperControls(
    isFlagMode: Boolean,
    canPlay: Boolean,
    onMoveUp: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onMoveDown: () -> Unit,
    onSelect: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        DirectionButton(
            text = "↑",
            enabled = canPlay,
            onClick = onMoveUp
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DirectionButton(
                text = "←",
                enabled = canPlay,
                onClick = onMoveLeft
            )

            Button(
                onClick = onSelect,
                enabled = canPlay,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFlagMode) Color(0xFFFFC107) else Color(0xFFE53935),
                    contentColor = if (isFlagMode) Color.Black else Color.White,
                    disabledContainerColor = Color(0xFF2C2C2C),
                    disabledContentColor = Color(0xFF777777)
                )
            ) {
                Text(
                    text = if (isFlagMode) "Флаг" else "Выбрать",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            DirectionButton(
                text = "→",
                enabled = canPlay,
                onClick = onMoveRight
            )
        }

        DirectionButton(
            text = "↓",
            enabled = canPlay,
            onClick = onMoveDown
        )
    }
}

@Composable
private fun DirectionButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF2C2C2C),
            contentColor = Color.White,
            disabledContainerColor = Color(0xFF202020),
            disabledContentColor = Color(0xFF777777)
        )
    ) {
        Text(
            text = text,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun MinesweeperCell(
    cell: MineCell,
    isSelected: Boolean,
    modifier: Modifier,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val backgroundColor = when {
        cell.isRevealed && cell.hasMine -> Color(0xFFD32F2F)
        cell.isRevealed -> Color(0xFFBDBDBD)
        cell.isFlagged -> Color(0xFF3F3525)
        else -> Color(0xFF2E3A40)
    }

    val borderColor = when {
        isSelected -> Color(0xFFFFC107)
        cell.isRevealed -> Color(0xFF8D8D8D)
        else -> Color(0xFF607D8B)
    }

    val borderWidth = if (isSelected) 2.dp else 1.dp

    val text = when {
        cell.isFlagged && !cell.isRevealed -> "🚩"
        cell.isRevealed && cell.hasMine -> "*"
        cell.isRevealed && cell.adjacentMines > 0 -> cell.adjacentMines.toString()
        else -> ""
    }

    Box(
        modifier = modifier
            .background(backgroundColor, RoundedCornerShape(2.dp))
            .border(borderWidth, borderColor, RoundedCornerShape(2.dp))
            .pointerInput(cell.isRevealed, cell.isFlagged) {
                detectTapGestures(
                    onLongPress = { onLongPress() },
                    onTap = { onTap() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        if (text.isNotEmpty()) {
            Text(
                text = text,
                color = mineCellTextColor(cell),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun emptyBoard(): List<MineCell> {
    return List(CELL_COUNT) { MineCell() }
}

private fun mineCellTextColor(cell: MineCell): Color {
    if (cell.isFlagged && !cell.isRevealed) {
        return Color(0xFFFFC107)
    }

    if (cell.hasMine) {
        return Color.White
    }

    return when (cell.adjacentMines) {
        1 -> Color(0xFF1565C0)
        2 -> Color(0xFF2E7D32)
        3 -> Color(0xFFC62828)
        4 -> Color(0xFF4527A0)
        5 -> Color(0xFF6D4C41)
        6 -> Color(0xFF00838F)
        7 -> Color.Black
        else -> Color(0xFF424242)
    }
}
