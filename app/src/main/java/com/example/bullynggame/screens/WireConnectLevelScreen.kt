package com.example.bullynggame.screens

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val CABLE_STAGE_COUNT = 5

private val ScreenBackground = Color(0xFF070A0F)
private val HudBackground = Color(0xFF101722)
private val HudStroke = Color(0xFF263344)
private val CableBlue = Color(0xFFE9EEF5)
private val StartGreen = Color(0xFF42E879)
private val FinishRed = Color(0xFFFF4B4B)
private val CoilActive = Color(0xFF65FF95)
private val CoilMetal = Color(0xFF8F9AA6)
private val Copper = Color(0xFFD98B38)

private data class NormalizedPoint(
    val x: Float,
    val y: Float
)

private data class CableStageConfig(
    val stageIndex: Int,
    val start: NormalizedPoint,
    val finish: NormalizedPoint,
    val coils: List<CableCoil>,
    val blades: List<CableBlade>,
    val insulators: List<CableInsulator> = emptyList()
)

private data class CableCoil(
    val id: String,
    val position: NormalizedPoint,
    val radius: Float
)

private data class CableBlade(
    val id: String,
    val position: NormalizedPoint,
    val radius: Float
)

private data class CableInsulator(
    val id: String,
    val position: NormalizedPoint,
    val radius: Float
)

private data class CableSegment(
    val from: Offset,
    val to: Offset,
    val points: List<Offset> = listOf(from, to)
)

private data class CableGameState(
    val stageIndex: Int = 0,
    val activeAnchor: Offset? = null,
    val fingerPosition: Offset? = null,
    val fixedSegments: List<CableSegment> = emptyList(),
    val activatedCoilIds: Set<String> = emptySet(),
    val isDragging: Boolean = false,
    val isError: Boolean = false,
    val isStageComplete: Boolean = false
)

private data class CoilWrapTracker(
    val coilId: String,
    val previousAngle: Float,
    val totalSweep: Float
)

private data class CoilWrapCandidate(
    val coil: CableCoil,
    val angle: Float
)

@Composable
fun WireConnectLevelScreen(
    onLevelCompleted: () -> Unit
) {
    var gameState by remember { mutableStateOf(CableGameState()) }
    var isLevelComplete by remember { mutableStateOf(false) }
    var burnedCableSegments by remember { mutableStateOf(emptyList<CableSegment>()) }
    var shockPoint by remember { mutableStateOf<Offset?>(null) }
    var shockToken by remember { mutableIntStateOf(0) }
    var shockFlashAlpha by remember { mutableFloatStateOf(0f) }
    var shakeOffsetX by remember { mutableFloatStateOf(0f) }
    var animationTime by remember { mutableFloatStateOf(0f) }

    val errorTone = remember {
        runCatching {
            ToneGenerator(AudioManager.STREAM_MUSIC, 70)
        }.getOrNull()
    }

    DisposableEffect(Unit) {
        onDispose {
            errorTone?.release()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            animationTime += 0.016f
            delay(16L)
        }
    }

    val config = CABLE_LEVEL_CONFIGS[gameState.stageIndex]

    fun resetWholeMiniGame() {
        gameState = CableGameState(stageIndex = 0)
        isLevelComplete = false
        burnedCableSegments = emptyList()
        shockPoint = null
        shockFlashAlpha = 0f
        shakeOffsetX = 0f
    }

    fun completeStage(
        activeAnchor: Offset,
        fixedSegments: List<CableSegment>,
        activatedCoilIds: Set<String>
    ) {
        gameState = gameState.copy(
            activeAnchor = activeAnchor,
            fingerPosition = null,
            fixedSegments = fixedSegments,
            activatedCoilIds = activatedCoilIds,
            isDragging = false,
            isError = false,
            isStageComplete = true
        )
    }

    fun updateDraggingState(
        activeAnchor: Offset,
        fingerPosition: Offset?,
        fixedSegments: List<CableSegment>,
        activatedCoilIds: Set<String>
    ) {
        gameState = gameState.copy(
            activeAnchor = activeAnchor,
            fingerPosition = fingerPosition,
            fixedSegments = fixedSegments,
            activatedCoilIds = activatedCoilIds,
            isDragging = fingerPosition != null,
            isError = false,
            isStageComplete = false
        )
    }

    fun stopDraggingWithoutError() {
        gameState = gameState.copy(
            fingerPosition = null,
            isDragging = false
        )
    }

    fun goToNextStage() {
        gameState = CableGameState(
            stageIndex = (gameState.stageIndex + 1).coerceAtMost(CABLE_STAGE_COUNT - 1)
        )
        burnedCableSegments = emptyList()
        shockPoint = null
        shockFlashAlpha = 0f
        shakeOffsetX = 0f
    }

    fun triggerErrorAndResetWholeGame(point: Offset, segments: List<CableSegment>) {
        if (gameState.isError) {
            return
        }

        errorTone?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 140)

        burnedCableSegments = segments
        shockPoint = point

        gameState = gameState.copy(
            activeAnchor = null,
            fingerPosition = null,
            fixedSegments = emptyList(),
            activatedCoilIds = emptySet(),
            isDragging = false,
            isError = true,
            isStageComplete = false
        )

        shockToken += 1
    }

    LaunchedEffect(gameState.isStageComplete, gameState.stageIndex) {
        if (!gameState.isStageComplete || gameState.isError) {
            return@LaunchedEffect
        }

        delay(620L)

        if (gameState.stageIndex == CABLE_LEVEL_CONFIGS.lastIndex) {
            isLevelComplete = true
        } else {
            goToNextStage()
        }
    }

    LaunchedEffect(shockToken) {
        if (shockToken == 0) {
            return@LaunchedEffect
        }

        repeat(8) { index ->
            shockFlashAlpha = if (index % 2 == 0) 0.50f else 0.18f
            shakeOffsetX = if (index % 2 == 0) 18f else -18f
            delay(42L)
        }

        shockFlashAlpha = 0.24f
        shakeOffsetX = 0f

        delay(260L)
        resetWholeMiniGame()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        val isTablet = minOf(maxWidth, maxHeight) >= 600.dp
        val outerPadding = if (isTablet) 10.dp else 4.dp
        val topPadding = if (isTablet) 8.dp else 4.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = outerPadding,
                    top = topPadding,
                    end = outerPadding,
                    bottom = outerPadding
                )
        ) {
            CableField(
                modifier = Modifier.fillMaxSize(),
                config = config,
                gameState = gameState,
                isLevelComplete = isLevelComplete,
                burnedCableSegments = burnedCableSegments,
                shockPoint = shockPoint,
                shockFlashAlpha = shockFlashAlpha,
                shakeOffsetX = shakeOffsetX,
                animationTime = animationTime,
                triggerErrorAndResetWholeGame = ::triggerErrorAndResetWholeGame,
                updateDraggingState = ::updateDraggingState,
                stopDraggingWithoutError = ::stopDraggingWithoutError,
                completeStage = ::completeStage
            )

            CableHudOverlay(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 12.dp, top = 10.dp),
                stageNumber = config.stageIndex + 1,
                activatedCoils = gameState.activatedCoilIds.size,
                totalCoils = config.coils.size
            )

            if (isLevelComplete) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.46f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .background(Color(0xDD111820), RoundedCornerShape(12.dp))
                            .border(1.dp, Color(0xFF3A4658), RoundedCornerShape(12.dp))
                            .padding(horizontal = 28.dp, vertical = 22.dp)
                    ) {
                        Text(
                            text = "Уровень пройден!",
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )

                        Button(
                            onClick = onLevelCompleted,
                            colors = ButtonDefaults.buttonColors(containerColor = StartGreen),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Дальше",
                                color = Color(0xFF06100B),
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CableHudOverlay(
    modifier: Modifier,
    stageNumber: Int,
    activatedCoils: Int,
    totalCoils: Int
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(36.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Уровень $stageNumber",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Black
        )

        Text(
            text = "$activatedCoils / $totalCoils",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun CableHud(
    modifier: Modifier,
    stageNumber: Int,
    activatedCoils: Int,
    totalCoils: Int,
    isCompact: Boolean,
    isLevelComplete: Boolean,
    onContinue: () -> Unit
) {
    Column(
        modifier = modifier
            .background(HudBackground, RoundedCornerShape(8.dp))
            .border(1.dp, HudStroke, RoundedCornerShape(8.dp))
            .padding(if (isCompact) 12.dp else 16.dp),
        verticalArrangement = if (isCompact) Arrangement.spacedBy(8.dp) else Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Уровень 10",
            color = Color.White,
            fontSize = if (isCompact) 18.sp else 22.sp,
            fontWeight = FontWeight.Black
        )
        Text(
            text = "Прокладка кабеля",
            color = Color(0xFFBFD9FF),
            fontSize = if (isCompact) 14.sp else 17.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Этап $stageNumber / $CABLE_STAGE_COUNT",
            color = Color(0xFFFFD76A),
            fontSize = if (isCompact) 14.sp else 16.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Катушки: $activatedCoils / $totalCoils",
            color = if (activatedCoils == totalCoils) CoilActive else Color(0xFFD6E3F5),
            fontSize = if (isCompact) 14.sp else 16.sp,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(CABLE_STAGE_COUNT) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isCompact) 5.dp else 7.dp)
                        .background(
                            color = when {
                                index < stageNumber - 1 -> CoilActive
                                index == stageNumber - 1 -> Color(0xFFFFD76A)
                                else -> Color(0xFF2C3746)
                            },
                            shape = RoundedCornerShape(50)
                        )
                )
            }
        }

        if (isLevelComplete) {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(containerColor = StartGreen),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Дальше",
                    color = Color(0xFF06100B),
                    fontWeight = FontWeight.Black,
                    fontSize = if (isCompact) 14.sp else 16.sp
                )
            }
        }
    }
}

@Composable
private fun CableField(
    modifier: Modifier,
    config: CableStageConfig,
    gameState: CableGameState,
    isLevelComplete: Boolean,
    burnedCableSegments: List<CableSegment>,
    shockPoint: Offset?,
    shockFlashAlpha: Float,
    shakeOffsetX: Float,
    animationTime: Float,
    triggerErrorAndResetWholeGame: (Offset, List<CableSegment>) -> Unit,
    updateDraggingState: (Offset, Offset?, List<CableSegment>, Set<String>) -> Unit,
    stopDraggingWithoutError: () -> Unit,
    completeStage: (Offset, List<CableSegment>, Set<String>) -> Unit
) {
    Box(
        modifier = modifier
            .graphicsLayer { translationX = shakeOffsetX }
            .background(Color(0xFF0B1018), RoundedCornerShape(8.dp))
            .border(1.dp, Color(0xFF273142), RoundedCornerShape(8.dp))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(config, isLevelComplete, gameState.stageIndex, gameState.isError, gameState.isStageComplete) {
                    val startHitRadius = 46.dp.toPx()
                    val finishHitRadius = 46.dp.toPx()
                    val coilHitRadius = 46.dp.toPx()
                    val cableCollisionRadius = 5.dp.toPx()
                    val anchorHitRadius = 52.dp.toPx()

                    var gestureActiveAnchor: Offset? = null
                    var gestureFixedSegments = emptyList<CableSegment>()
                    var gestureCoilIds = emptySet<String>()
                    var gestureWrapTracker: CoilWrapTracker? = null
                    var gestureIsLive = false

                    detectDragGestures(
                        onDragStart = { touch ->
                            if (isLevelComplete || gameState.isError || gameState.isStageComplete) {
                                gestureIsLive = false
                                return@detectDragGestures
                            }

                            val startPoint = normalizedToPx(config.start, size)
                            val currentAnchor = gameState.activeAnchor ?: startPoint

                            val canStartFromAnchor = distance(touch, currentAnchor) <= anchorHitRadius
                            val canStartFromInitialStart = gameState.fixedSegments.isEmpty() &&
                                    isNearStart(touch, config, size, startHitRadius)

                            if (!canStartFromAnchor && !canStartFromInitialStart) {
                                gestureIsLive = false
                                return@detectDragGestures
                            }

                            gestureActiveAnchor = currentAnchor
                            gestureFixedSegments = gameState.fixedSegments
                            gestureCoilIds = gameState.activatedCoilIds
                            gestureWrapTracker = null
                            gestureIsLive = true

                            updateDraggingState(
                                currentAnchor,
                                touch,
                                gestureFixedSegments,
                                gestureCoilIds
                            )
                        },
                        onDrag = { change, _ ->
                            if (!gestureIsLive) {
                                return@detectDragGestures
                            }

                            change.consume()

                            val anchor = gestureActiveAnchor ?: normalizedToPx(config.start, size)
                            val currentPoint = change.position
                            val previousPoint = gameState.fingerPosition ?: anchor

                            val activeSegment = buildVisibleCableSegmentAroundCoil(
                                from = anchor,
                                to = currentPoint,
                                config = config,
                                canvasSize = size,
                                activatedCoilIds = gestureCoilIds
                            )

                            val allVisibleSegments = gestureFixedSegments + activeSegment

                            if (detectOutOfBounds(currentPoint, size)) {
                                gestureIsLive = false
                                triggerErrorAndResetWholeGame(
                                    clampToCanvas(currentPoint, size),
                                    allVisibleSegments
                                )
                                return@detectDragGestures
                            }

                            val bladeHit = findFirstBladeHit(
                                from = previousPoint,
                                to = currentPoint,
                                config = config,
                                canvasSize = size,
                                cableRadius = cableCollisionRadius
                            )

                            if (bladeHit != null) {
                                gestureIsLive = false
                                triggerErrorAndResetWholeGame(bladeHit.point, allVisibleSegments)
                                return@detectDragGestures
                            }

                            val wrapCandidate = findWrapCandidateCoil(
                                point = currentPoint,
                                config = config,
                                canvasSize = size,
                                activatedCoilIds = gestureCoilIds
                            )

                            gestureWrapTracker = updateWrapTracker(
                                current = gestureWrapTracker,
                                candidate = wrapCandidate
                            )

                            val completedCoil = if (isWrapComplete(gestureWrapTracker)) {
                                config.coils.firstOrNull { coil ->
                                    coil.id == gestureWrapTracker?.coilId && coil.id !in gestureCoilIds
                                }
                            } else {
                                null
                            }

                            if (completedCoil != null) {
                                val coilPoint = normalizedToPx(completedCoil.position, size)
                                val coilRadius = coilRadiusPx(completedCoil, size)

                                val wrappedSegment = buildWrappedCoilSegment(
                                    from = anchor,
                                    finger = currentPoint,
                                    coilCenter = coilPoint,
                                    coilRadius = coilRadius
                                )

                                val newAnchor = wrappedSegment.to

                                gestureFixedSegments = gestureFixedSegments + wrappedSegment
                                gestureCoilIds = gestureCoilIds + completedCoil.id
                                gestureActiveAnchor = newAnchor
                                gestureWrapTracker = null

                                updateDraggingState(
                                    newAnchor,
                                    currentPoint,
                                    gestureFixedSegments,
                                    gestureCoilIds
                                )

                                return@detectDragGestures
                            }

                            if (isNearFinish(currentPoint, config, size, finishHitRadius)) {
                                if (!canFinish(config, gestureCoilIds)) {
                                    gestureIsLive = false
                                    triggerErrorAndResetWholeGame(currentPoint, allVisibleSegments)
                                    return@detectDragGestures
                                }

                                val finishPoint = normalizedToPx(config.finish, size)
                                val finalSegment = CableSegment(anchor, finishPoint)
                                val finalSegments = gestureFixedSegments + finalSegment

                                gestureIsLive = false
                                completeStage(
                                    finishPoint,
                                    finalSegments,
                                    gestureCoilIds
                                )

                                return@detectDragGestures
                            }

                            updateDraggingState(
                                anchor,
                                currentPoint,
                                gestureFixedSegments,
                                gestureCoilIds
                            )
                        },
                        onDragEnd = {
                            if (!gestureIsLive) {
                                return@detectDragGestures
                            }

                            gestureIsLive = false
                            stopDraggingWithoutError()
                        },
                        onDragCancel = {
                            if (gestureIsLive) {
                                gestureIsLive = false
                                stopDraggingWithoutError()
                            }
                        }
                    )
                }
        ) {
            drawCablePuzzleField(
                config = config,
                gameState = gameState,
                burnedCableSegments = burnedCableSegments,
                shockPoint = shockPoint,
                shockFlashAlpha = shockFlashAlpha,
                animationTime = animationTime
            )
        }

        if (gameState.isError) {
            Text(
                text = "Током шарахнуло!",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color(0xCCB71923), RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFFFF9A9A), RoundedCornerShape(8.dp))
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            )
        }
    }
}

private fun buildWrappedCoilSegment(
    from: Offset,
    finger: Offset,
    coilCenter: Offset,
    coilRadius: Float
): CableSegment {
    val approachAngle = kotlin.math.atan2(from.y - coilCenter.y, from.x - coilCenter.x)
    val fingerAngle = kotlin.math.atan2(finger.y - coilCenter.y, finger.x - coilCenter.x)

    var delta = fingerAngle - approachAngle

    while (delta > PI.toFloat()) {
        delta -= PI.toFloat() * 2f
    }

    while (delta < -PI.toFloat()) {
        delta += PI.toFloat() * 2f
    }

    if (kotlin.math.abs(delta) < PI.toFloat() * 1.15f) {
        delta = if (delta >= 0f) PI.toFloat() * 1.20f else -PI.toFloat() * 1.20f
    }

    val wrapRadius = coilRadius * 1.03f

    val entryPoint = Offset(
        x = coilCenter.x + cos(approachAngle) * wrapRadius,
        y = coilCenter.y + sin(approachAngle) * wrapRadius
    )

    val steps = 24
    val arcPoints = List(steps + 1) { index ->
        val angle = approachAngle + delta * index / steps
        Offset(
            x = coilCenter.x + cos(angle) * wrapRadius,
            y = coilCenter.y + sin(angle) * wrapRadius
        )
    }

    val exitPoint = arcPoints.last()

    return CableSegment(
        from = from,
        to = exitPoint,
        points = buildList {
            add(from)
            add(entryPoint)
            addAll(arcPoints)
            add(exitPoint)
        }
    )
}

private fun DrawScope.drawCablePuzzleField(
    config: CableStageConfig,
    gameState: CableGameState,
    burnedCableSegments: List<CableSegment>,
    shockPoint: Offset?,
    shockFlashAlpha: Float,
    animationTime: Float
) {
    val intSize = size.toIntSize()
    val startPoint = normalizedToPx(config.start, intSize)
    val activeAnchor = gameState.activeAnchor ?: startPoint

    drawPerforatedBackground()

    config.insulators.forEach { insulator ->
        drawInsulatorBase(insulator, intSize)
    }

    if (burnedCableSegments.isNotEmpty()) {
        drawBurnedCableSegments(burnedCableSegments, animationTime)
    }

    drawFixedCableSegments(
        segments = gameState.fixedSegments,
        isPowered = gameState.isStageComplete
    )

    gameState.fingerPosition?.let { finger ->
        drawActiveCableSegment(
            from = activeAnchor,
            to = finger,
            config = config,
            canvasSize = intSize,
            activatedCoilIds = gameState.activatedCoilIds
        )
    }

    config.coils.forEach { coil ->
        drawCoil(
            coil = coil,
            canvasSize = intSize,
            isActive = coil.id in gameState.activatedCoilIds,
            animationTime = animationTime
        )
    }

    config.blades.forEachIndexed { index, blade ->
        drawBlade(
            blade = blade,
            canvasSize = intSize,
            rotation = animationTime * (2.9f + index * 0.35f) + index
        )
    }

    config.insulators.forEach { insulator ->
        drawInsulatorTop(insulator, intSize)
    }

    drawSourceSocket(startPoint)

    val freeCableEnd = gameState.fingerPosition ?: activeAnchor

    drawActiveCablePort(
        position = freeCableEnd,
        isDragging = gameState.isDragging,
        animationTime = animationTime
    )

    drawFinishPort(
        position = normalizedToPx(config.finish, intSize),
        canAccept = canFinish(config, gameState.activatedCoilIds),
        animationTime = animationTime
    )

    shockPoint?.let { point ->
        drawShockBurst(point, animationTime)
    }

    if (shockFlashAlpha > 0f) {
        drawRect(Color(0xFFFF1B1B).copy(alpha = shockFlashAlpha.coerceIn(0f, 0.65f)))
    }
}

private fun DrawScope.drawFixedCableSegments(
    segments: List<CableSegment>,
    isPowered: Boolean
) {
    segments.forEach { segment ->
        drawCableSegment(
            from = segment.from,
            to = segment.to,
            points = segment.points,
            isActive = false,
            isPowered = isPowered
        )
    }
}

private fun DrawScope.drawActiveCableSegment(
    from: Offset,
    to: Offset,
    config: CableStageConfig,
    canvasSize: IntSize,
    activatedCoilIds: Set<String>
) {
    val routedSegment = buildVisibleCableSegmentAroundCoil(
        from = from,
        to = to,
        config = config,
        canvasSize = canvasSize,
        activatedCoilIds = activatedCoilIds
    )

    drawCableSegment(
        from = routedSegment.from,
        to = routedSegment.to,
        points = routedSegment.points,
        isActive = true,
        isPowered = false
    )
}

private data class CoilRouteHit(
    val coil: CableCoil,
    val progress: Float
)

private fun buildVisibleCableSegmentAroundCoil(
    from: Offset,
    to: Offset,
    config: CableStageConfig,
    canvasSize: IntSize,
    activatedCoilIds: Set<String>
): CableSegment {
    val routeHit = findFirstCableRouteCoil(
        from = from,
        to = to,
        config = config,
        canvasSize = canvasSize,
        activatedCoilIds = activatedCoilIds
    ) ?: return CableSegment(from = from, to = to)

    val coilCenter = normalizedToPx(routeHit.coil.position, canvasSize)
    val coilRadius = coilRadiusPx(routeHit.coil, canvasSize)

    return buildCableAroundCoilVisual(
        from = from,
        to = to,
        coilCenter = coilCenter,
        coilRadius = coilRadius
    )
}

private fun findFirstCableRouteCoil(
    from: Offset,
    to: Offset,
    config: CableStageConfig,
    canvasSize: IntSize,
    activatedCoilIds: Set<String>
): CoilRouteHit? {
    val direction = to - from
    val lengthSquared = direction.x * direction.x + direction.y * direction.y

    if (lengthSquared <= 0.0001f) {
        return null
    }

    return config.coils.mapNotNull { coil ->
        if (coil.id in activatedCoilIds) {
            return@mapNotNull null
        }

        val center = normalizedToPx(coil.position, canvasSize)
        val radius = coilRadiusPx(coil, canvasSize)

        val distanceToCable = distancePointToSegment(center, from, to)

        // Кабель должен обходить катушку только когда реально касается её зоны,
        // а не когда проходит далеко рядом.
        if (distanceToCable > radius * 1.03f) {
            return@mapNotNull null
        }

        val progress = (((center.x - from.x) * direction.x + (center.y - from.y) * direction.y) / lengthSquared)
            .coerceIn(0f, 1f)

        // Не маршрутизируем, если катушка почти в начале или почти в конце сегмента.
        if (progress < 0.06f || progress > 0.94f) {
            return@mapNotNull null
        }

        CoilRouteHit(
            coil = coil,
            progress = progress
        )
    }.minByOrNull { it.progress }
}

private fun buildCableAroundCoilVisual(
    from: Offset,
    to: Offset,
    coilCenter: Offset,
    coilRadius: Float
): CableSegment {
    val fromAngle = kotlin.math.atan2(from.y - coilCenter.y, from.x - coilCenter.x)
    val toAngle = kotlin.math.atan2(to.y - coilCenter.y, to.x - coilCenter.x)

    var delta = toAngle - fromAngle

    while (delta > PI.toFloat()) {
        delta -= PI.toFloat() * 2f
    }

    while (delta < -PI.toFloat()) {
        delta += PI.toFloat() * 2f
    }

    val wrapRadius = coilRadius * 1.03f

    val entryPoint = Offset(
        x = coilCenter.x + cos(fromAngle) * wrapRadius,
        y = coilCenter.y + sin(fromAngle) * wrapRadius
    )

    val exitPoint = Offset(
        x = coilCenter.x + cos(toAngle) * wrapRadius,
        y = coilCenter.y + sin(toAngle) * wrapRadius
    )

    val steps = 18
    val arcPoints = List(steps + 1) { index ->
        val angle = fromAngle + delta * index / steps
        Offset(
            x = coilCenter.x + cos(angle) * wrapRadius,
            y = coilCenter.y + sin(angle) * wrapRadius
        )
    }

    return CableSegment(
        from = from,
        to = to,
        points = buildList {
            add(from)
            add(entryPoint)
            addAll(arcPoints)
            add(exitPoint)
            add(to)
        }
    )
}

private fun DrawScope.drawCableSegment(
    from: Offset,
    to: Offset,
    isActive: Boolean,
    isPowered: Boolean,
    points: List<Offset> = listOf(from, to)
) {
    val stroke = fixedCableStrokeWidth()
    val alpha = if (isActive) 0.92f else 1f

    if (points.size < 2) {
        return
    }

    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { point ->
            lineTo(point.x, point.y)
        }
    }

    drawPath(
        path = path,
        color = Color.Black.copy(alpha = 0.58f),
        style = Stroke(width = stroke + 3.dp.toPx(), cap = StrokeCap.Round)
    )

    drawPath(
        path = path,
        color = if (isPowered) CoilActive.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.20f),
        style = Stroke(width = stroke + 1.5f.dp.toPx(), cap = StrokeCap.Round)
    )

    drawPath(
        path = path,
        color = Color(0xFFE9EEF5).copy(alpha = alpha),
        style = Stroke(width = stroke, cap = StrokeCap.Round)
    )

    drawPath(
        path = path,
        color = Color.White.copy(alpha = if (isActive) 0.72f else 0.46f),
        style = Stroke(width = max(1.2.dp.toPx(), stroke * 0.28f), cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawBurnedCableSegments(
    segments: List<CableSegment>,
    animationTime: Float
) {
    segments.forEachIndexed { index, segment ->
        val jitter = sin(animationTime * 54f + index * 1.7f) * 4.dp.toPx()
        val jitteredPoints = segment.points.map { point ->
            Offset(
                x = point.x + jitter,
                y = point.y - jitter * 0.45f
            )
        }

        if (jitteredPoints.size < 2) {
            return@forEachIndexed
        }

        val path = Path().apply {
            moveTo(jitteredPoints.first().x, jitteredPoints.first().y)
            jitteredPoints.drop(1).forEach { point ->
                lineTo(point.x, point.y)
            }
        }

        drawPath(
            path = path,
            color = Color(0xFFFF3B30).copy(alpha = 0.62f),
            style = Stroke(width = fixedCableStrokeWidth() + 3.dp.toPx(), cap = StrokeCap.Round)
        )

        drawPath(
            path = path,
            color = Color(0xFFFFC107).copy(alpha = 0.78f),
            style = Stroke(width = max(2.dp.toPx(), fixedCableStrokeWidth() * 0.42f), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.fixedCableStrokeWidth(): Float {
    val minDimension = min(size.width, size.height)
    return max(2.2.dp.toPx(), minDimension * 0.0038f).coerceAtMost(4.dp.toPx())
}

private fun DrawScope.drawSourceSocket(position: Offset) {
    val radius = portRadius() * 0.72f

    drawCircle(
        color = Color.Black.copy(alpha = 0.50f),
        radius = radius * 1.25f,
        center = position
    )
    drawCircle(
        color = Color(0xFF59616D),
        radius = radius,
        center = position
    )
    drawCircle(
        color = Color(0xFF151B23),
        radius = radius * 0.62f,
        center = position
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.46f),
        radius = radius * 0.34f,
        center = position
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.38f),
        radius = radius,
        center = position,
        style = Stroke(width = 2.dp.toPx())
    )
}

private fun findWrapCandidateCoil(
    point: Offset,
    config: CableStageConfig,
    canvasSize: IntSize,
    activatedCoilIds: Set<String>
): CoilWrapCandidate? {
    return config.coils.mapNotNull { coil ->
        if (coil.id in activatedCoilIds) {
            return@mapNotNull null
        }

        val center = normalizedToPx(coil.position, canvasSize)
        val radius = coilRadiusPx(coil, canvasSize)
        val distanceToCenter = distance(point, center)

        val minWrapRadius = radius * 0.70f
        val maxWrapRadius = radius * 2.65f

        if (distanceToCenter !in minWrapRadius..maxWrapRadius) {
            return@mapNotNull null
        }

        CoilWrapCandidate(
            coil = coil,
            angle = kotlin.math.atan2(point.y - center.y, point.x - center.x)
        )
    }.minByOrNull { candidate ->
        val center = normalizedToPx(candidate.coil.position, canvasSize)
        val radius = coilRadiusPx(candidate.coil, canvasSize)

        kotlin.math.abs(distance(point, center) - radius * 1.25f)
    }
}

private fun updateWrapTracker(
    current: CoilWrapTracker?,
    candidate: CoilWrapCandidate?
): CoilWrapTracker? {
    if (candidate == null) {
        return current
    }

    if (current == null || current.coilId != candidate.coil.id) {
        return CoilWrapTracker(
            coilId = candidate.coil.id,
            previousAngle = candidate.angle,
            totalSweep = 0f
        )
    }

    var delta = candidate.angle - current.previousAngle

    while (delta > PI.toFloat()) {
        delta -= PI.toFloat() * 2f
    }

    while (delta < -PI.toFloat()) {
        delta += PI.toFloat() * 2f
    }

    if (kotlin.math.abs(delta) > PI.toFloat() * 0.75f) {
        return current.copy(previousAngle = candidate.angle)
    }

    return current.copy(
        previousAngle = candidate.angle,
        totalSweep = current.totalSweep + delta
    )
}

private fun isWrapComplete(tracker: CoilWrapTracker?): Boolean {
    return tracker != null && kotlin.math.abs(tracker.totalSweep) >= PI.toFloat() * 0.42f
}

private fun DrawScope.drawActiveCablePort(
    position: Offset,
    isDragging: Boolean,
    animationTime: Float
) {
    val radius = portRadius()
    val pulseValue = pulse(animationTime * 5f)

    drawCircle(
        color = StartGreen.copy(alpha = 0.16f),
        radius = radius * (1.75f + pulseValue * 0.18f),
        center = position
    )
    drawCircle(
        color = StartGreen.copy(alpha = if (isDragging) 0.34f else 0.24f),
        radius = radius * (1.30f + pulseValue * 0.12f),
        center = position
    )
    drawCircle(color = Color(0xFF082111), radius = radius * 1.04f, center = position)
    drawCircle(color = StartGreen, radius = radius * 0.78f, center = position)
    drawCircle(color = Color.White.copy(alpha = 0.58f), radius = radius * 0.26f, center = position)
    drawCircle(
        color = Color.White.copy(alpha = 0.60f),
        radius = radius,
        center = position,
        style = Stroke(width = 2.dp.toPx())
    )
}

private fun DrawScope.drawPerforatedBackground() {
    drawRect(Color(0xFF080C12))

    val step = 24.dp.toPx()
    val dotRadius = 1.7.dp.toPx()
    var y = step * 0.5f
    var row = 0
    while (y < size.height) {
        var x = step * 0.5f + if (row % 2 == 0) 0f else step * 0.5f
        while (x < size.width) {
            drawCircle(
                color = Color(0xFF1A2430),
                radius = dotRadius,
                center = Offset(x, y)
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.38f),
                radius = dotRadius * 0.52f,
                center = Offset(x, y)
            )
            x += step
        }
        y += step
        row += 1
    }

    drawRect(Color(0x99000000), size = Size(size.width, 12.dp.toPx()))
    drawRect(
        color = Color(0x77000000),
        topLeft = Offset(0f, size.height - 18.dp.toPx()),
        size = Size(size.width, 18.dp.toPx())
    )
}

private fun DrawScope.drawFinishPort(
    position: Offset,
    canAccept: Boolean,
    animationTime: Float
) {
    val radius = portRadius()
    val pulseValue = pulse(animationTime * 5f + 1.3f)
    val alpha = if (canAccept) 1f else 0.48f
    drawCircle(
        color = FinishRed.copy(alpha = if (canAccept) 0.24f else 0.10f),
        radius = radius * (1.8f + pulseValue * 0.26f),
        center = position
    )
    drawCircle(color = Color(0xFF2A0A0A), radius = radius * 1.10f, center = position)
    drawCircle(color = FinishRed.copy(alpha = alpha), radius = radius * 0.82f, center = position)
    drawCircle(
        color = if (canAccept) Color.White.copy(alpha = 0.62f) else Color(0xFF5F6670),
        radius = radius,
        center = position,
        style = Stroke(width = 2.dp.toPx())
    )
}

private fun DrawScope.drawCoil(
    coil: CableCoil,
    canvasSize: IntSize,
    isActive: Boolean,
    animationTime: Float
) {
    val center = normalizedToPx(coil.position, canvasSize)
    val radius = coilRadiusPx(coil, canvasSize)
    val pulseValue = pulse(animationTime * 5f + coil.id.hashCode())

    if (isActive) {
        drawCircle(
            color = CoilActive.copy(alpha = 0.20f + pulseValue * 0.10f),
            radius = radius * 1.70f,
            center = center
        )
        drawCircle(
            color = CoilActive.copy(alpha = 0.24f),
            radius = radius * 1.18f,
            center = center,
            style = Stroke(width = 7.dp.toPx())
        )
    }

    drawCircle(color = Color.Black.copy(alpha = 0.46f), radius = radius * 1.18f, center = center)
    drawCircle(color = Color(0xFF2C333D), radius = radius * 1.04f, center = center)
    drawCircle(
        color = CoilMetal,
        radius = radius,
        center = center,
        style = Stroke(width = 8.dp.toPx())
    )
    drawCircle(color = Color(0xFF0A0E14), radius = radius * 0.62f, center = center)

    repeat(6) { index ->
        val top = center.y - radius * 0.70f + index * radius * 0.28f
        val left = center.x - radius * 0.66f
        val right = center.x + radius * 0.66f
        val wave = sin(animationTime * if (isActive) 7f else 2f + index) * radius * 0.10f
        drawLine(
            color = if (isActive) Color(0xFFFFD062) else Copper,
            start = Offset(left, top + wave),
            end = Offset(right, top - wave),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    if (isActive) {
        repeat(3) { index ->
            val inset = radius * (0.18f + index * 0.10f)
            drawArc(
                color = CableBlue.copy(alpha = 0.72f),
                startAngle = 205f + index * 12f,
                sweepAngle = 285f,
                useCenter = false,
                topLeft = Offset(center.x - radius + inset, center.y - radius + inset),
                size = Size((radius - inset) * 2f, (radius - inset) * 2f),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        repeat(8) { index ->
            val angle = index * PI.toFloat() / 4f + animationTime * 1.4f
            drawLine(
                color = Color.White.copy(alpha = 0.45f),
                start = Offset(center.x + cos(angle) * radius * 0.72f, center.y + sin(angle) * radius * 0.72f),
                end = Offset(center.x + cos(angle) * radius * 1.12f, center.y + sin(angle) * radius * 1.12f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawBlade(
    blade: CableBlade,
    canvasSize: IntSize,
    rotation: Float
) {
    val center = normalizedToPx(blade.position, canvasSize)
    val radius = bladeRadiusPx(blade, canvasSize)

    drawCircle(color = Color(0x33FF3D3D), radius = radius * 1.42f, center = center)
    drawCircle(
        color = Color(0xFFFF5252).copy(alpha = 0.42f),
        radius = radius * 1.10f,
        center = center,
        style = Stroke(width = 2.dp.toPx())
    )

    repeat(3) { index ->
        val angle = rotation + index * (PI.toFloat() * 2f / 3f)
        val path = Path().apply {
            moveTo(
                center.x + cos(angle - 0.34f) * radius * 0.30f,
                center.y + sin(angle - 0.34f) * radius * 0.30f
            )
            lineTo(
                center.x + cos(angle) * radius,
                center.y + sin(angle) * radius
            )
            lineTo(
                center.x + cos(angle + 0.34f) * radius * 0.30f,
                center.y + sin(angle + 0.34f) * radius * 0.30f
            )
            close()
        }
        drawPath(color = Color(0xFFE9EEF5), path = path)
        drawPath(
            color = Color(0xFF718091),
            path = path,
            style = Stroke(width = 1.5.dp.toPx())
        )
    }

    drawCircle(color = Color(0xFF222B35), radius = radius * 0.22f, center = center)
    drawCircle(color = Color(0xFFC8D0DA), radius = radius * 0.11f, center = center)
}

private fun DrawScope.drawInsulatorBase(insulator: CableInsulator, canvasSize: IntSize) {
    val center = normalizedToPx(insulator.position, canvasSize)
    val radius = insulatorRadiusPx(insulator, canvasSize)
    drawCircle(
        color = Color.Black.copy(alpha = 0.38f),
        radius = radius * 1.13f,
        center = Offset(center.x + 3.dp.toPx(), center.y + 4.dp.toPx())
    )
    drawCircle(
        color = Color(0xFF384352),
        radius = radius,
        center = center
    )
}

private fun DrawScope.drawInsulatorTop(insulator: CableInsulator, canvasSize: IntSize) {
    val center = normalizedToPx(insulator.position, canvasSize)
    val radius = insulatorRadiusPx(insulator, canvasSize)
    drawCircle(
        color = Color(0xAA111820),
        radius = radius * 0.68f,
        center = center,
        style = Stroke(width = 2.5.dp.toPx())
    )
    repeat(6) { index ->
        val angle = index * PI.toFloat() / 3f
        drawLine(
            color = Color(0xFFE7F0FF).copy(alpha = 0.34f),
            start = Offset(center.x + cos(angle) * radius * 0.22f, center.y + sin(angle) * radius * 0.22f),
            end = Offset(center.x + cos(angle) * radius * 0.82f, center.y + sin(angle) * radius * 0.82f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawShockBurst(point: Offset, animationTime: Float) {
    val pulseValue = pulse(animationTime * 10f)
    drawCircle(
        color = FinishRed.copy(alpha = 0.28f),
        radius = 28.dp.toPx() + pulseValue * 18.dp.toPx(),
        center = point
    )
    repeat(14) { index ->
        val angle = index * (PI.toFloat() * 2f / 14f) + animationTime * 2.2f
        val inner = 9.dp.toPx() + (index % 3) * 3.dp.toPx()
        val outer = 30.dp.toPx() + pulse(animationTime * 7f + index) * 20.dp.toPx()
        val middle = (inner + outer) * 0.52f
        val path = Path().apply {
            moveTo(point.x + cos(angle) * inner, point.y + sin(angle) * inner)
            lineTo(point.x + cos(angle + 0.16f) * middle, point.y + sin(angle + 0.16f) * middle)
            lineTo(point.x + cos(angle) * outer, point.y + sin(angle) * outer)
        }
        drawPath(
            path = path,
            color = if (index % 2 == 0) Color(0xFFFFD54F) else Color.White,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.portRadius(): Float {
    val minDimension = min(size.width, size.height)
    return max(28.dp.toPx(), minDimension * 0.045f).coerceAtMost(44.dp.toPx())
}

private data class BladeHit(
    val point: Offset,
    val progress: Float
)

private fun findFirstBladeHit(
    from: Offset,
    to: Offset,
    config: CableStageConfig,
    canvasSize: IntSize,
    cableRadius: Float
): BladeHit? {
    val direction = to - from
    val lengthSquared = direction.x * direction.x + direction.y * direction.y

    if (lengthSquared <= 0.0001f) {
        return null
    }

    return config.blades.mapNotNull { blade ->
        val center = normalizedToPx(blade.position, canvasSize)
        val radius = bladeRadiusPx(blade, canvasSize) + cableRadius

        if (distancePointToSegment(center, from, to) > radius) {
            return@mapNotNull null
        }

        val progress = (((center.x - from.x) * direction.x + (center.y - from.y) * direction.y) / lengthSquared)
            .coerceIn(0f, 1f)

        BladeHit(point = center, progress = progress)
    }.minByOrNull { it.progress }
}

private fun isNearStart(
    position: Offset,
    config: CableStageConfig,
    canvasSize: IntSize,
    hitRadius: Float
): Boolean {
    return distance(position, normalizedToPx(config.start, canvasSize)) <= hitRadius
}

private fun isNearFinish(
    position: Offset,
    config: CableStageConfig,
    canvasSize: IntSize,
    hitRadius: Float
): Boolean {
    return distance(position, normalizedToPx(config.finish, canvasSize)) <= hitRadius
}


private fun canFinish(
    config: CableStageConfig,
    activatedCoilIds: Set<String>
): Boolean {
    return config.coils.all { it.id in activatedCoilIds }
}


private fun normalizedToPx(
    point: NormalizedPoint,
    canvasSize: IntSize
): Offset {
    return Offset(
        x = point.x.coerceIn(0f, 1f) * canvasSize.width,
        y = point.y.coerceIn(0f, 1f) * canvasSize.height
    )
}

private fun coilRadiusPx(
    coil: CableCoil,
    canvasSize: IntSize
): Float {
    val minDimension = min(canvasSize.width, canvasSize.height).toFloat()
    val minRadius = 30f
    val maxRadius = max(minRadius, minDimension * 0.12f)
    return (coil.radius * min(canvasSize.width, canvasSize.height))
        .coerceIn(minRadius, maxRadius)
}

private fun bladeRadiusPx(
    blade: CableBlade,
    canvasSize: IntSize
): Float {
    val minDimension = min(canvasSize.width, canvasSize.height).toFloat()
    val minRadius = 28f
    val maxRadius = max(minRadius, minDimension * 0.11f)
    return (blade.radius * min(canvasSize.width, canvasSize.height))
        .coerceIn(minRadius, maxRadius)
}

private fun insulatorRadiusPx(
    insulator: CableInsulator,
    canvasSize: IntSize
): Float {
    val minDimension = min(canvasSize.width, canvasSize.height).toFloat()
    val minRadius = 24f
    val maxRadius = max(minRadius, minDimension * 0.10f)
    return (insulator.radius * minDimension).coerceIn(minRadius, maxRadius)
}

private fun clampToCanvas(point: Offset, canvasSize: IntSize): Offset {
    return Offset(
        x = point.x.coerceIn(0f, canvasSize.width.toFloat()),
        y = point.y.coerceIn(0f, canvasSize.height.toFloat())
    )
}

private fun detectOutOfBounds(point: Offset, canvasSize: IntSize): Boolean {
    return point.x < 0f ||
        point.y < 0f ||
        point.x > canvasSize.width ||
        point.y > canvasSize.height
}


private fun distancePointToSegment(
    point: Offset,
    from: Offset,
    to: Offset
): Float {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val lengthSquared = dx * dx + dy * dy
    if (lengthSquared <= 0.0001f) {
        return distance(point, from)
    }

    val t = (((point.x - from.x) * dx + (point.y - from.y) * dy) / lengthSquared)
        .coerceIn(0f, 1f)
    val projection = Offset(
        x = from.x + t * dx,
        y = from.y + t * dy
    )
    return distance(point, projection)
}

private fun distance(first: Offset, second: Offset): Float {
    val dx = first.x - second.x
    val dy = first.y - second.y
    return sqrt(dx * dx + dy * dy)
}


private fun pulse(value: Float): Float {
    return ((sin(value) + 1f) / 2f).coerceIn(0f, 1f)
}

private fun Size.toIntSize(): IntSize {
    return IntSize(width.toInt(), height.toInt())
}

private val CABLE_LEVEL_CONFIGS = listOf(
    CableStageConfig(
        stageIndex = 0,
        start = NormalizedPoint(0.08f, 0.52f),
        finish = NormalizedPoint(0.92f, 0.52f),
        coils = listOf(
            CableCoil(id = "stage1-coil1", position = NormalizedPoint(0.36f, 0.30f), radius = 0.078f),
            CableCoil(id = "stage1-coil2", position = NormalizedPoint(0.38f, 0.72f), radius = 0.078f)
        ),
        blades = emptyList()
    ),
    CableStageConfig(
        stageIndex = 1,
        start = NormalizedPoint(0.08f, 0.52f),
        finish = NormalizedPoint(0.92f, 0.52f),
        coils = listOf(
            CableCoil(id = "stage2-coil1", position = NormalizedPoint(0.34f, 0.28f), radius = 0.074f),
            CableCoil(id = "stage2-coil2", position = NormalizedPoint(0.36f, 0.72f), radius = 0.074f),
            CableCoil(id = "stage2-coil3", position = NormalizedPoint(0.66f, 0.48f), radius = 0.074f)
        ),
        blades = listOf(
            CableBlade(id = "stage2-blade1", position = NormalizedPoint(0.54f, 0.50f), radius = 0.065f)
        )
    ),
    CableStageConfig(
        stageIndex = 2,
        start = NormalizedPoint(0.08f, 0.50f),
        finish = NormalizedPoint(0.92f, 0.50f),
        coils = listOf(
            CableCoil(id = "stage3-coil1", position = NormalizedPoint(0.28f, 0.32f), radius = 0.070f),
            CableCoil(id = "stage3-coil2", position = NormalizedPoint(0.46f, 0.72f), radius = 0.070f),
            CableCoil(id = "stage3-coil3", position = NormalizedPoint(0.72f, 0.30f), radius = 0.070f)
        ),
        blades = listOf(
            CableBlade(id = "stage3-blade1", position = NormalizedPoint(0.42f, 0.46f), radius = 0.060f),
            CableBlade(id = "stage3-blade2", position = NormalizedPoint(0.62f, 0.58f), radius = 0.060f)
        )
    ),
    CableStageConfig(
        stageIndex = 3,
        start = NormalizedPoint(0.08f, 0.50f),
        finish = NormalizedPoint(0.92f, 0.50f),
        coils = listOf(
            CableCoil(id = "stage4-coil1", position = NormalizedPoint(0.24f, 0.70f), radius = 0.066f),
            CableCoil(id = "stage4-coil2", position = NormalizedPoint(0.38f, 0.26f), radius = 0.066f),
            CableCoil(id = "stage4-coil3", position = NormalizedPoint(0.58f, 0.72f), radius = 0.066f),
            CableCoil(id = "stage4-coil4", position = NormalizedPoint(0.76f, 0.34f), radius = 0.066f)
        ),
        blades = listOf(
            CableBlade(id = "stage4-blade1", position = NormalizedPoint(0.30f, 0.48f), radius = 0.056f),
            CableBlade(id = "stage4-blade2", position = NormalizedPoint(0.50f, 0.50f), radius = 0.060f),
            CableBlade(id = "stage4-blade3", position = NormalizedPoint(0.68f, 0.56f), radius = 0.056f)
        )
    ),
    CableStageConfig(
        stageIndex = 4,
        start = NormalizedPoint(0.08f, 0.50f),
        finish = NormalizedPoint(0.92f, 0.50f),
        coils = listOf(
            CableCoil(id = "stage5-coil1", position = NormalizedPoint(0.22f, 0.68f), radius = 0.062f),
            CableCoil(id = "stage5-coil2", position = NormalizedPoint(0.34f, 0.24f), radius = 0.062f),
            CableCoil(id = "stage5-coil3", position = NormalizedPoint(0.50f, 0.74f), radius = 0.062f),
            CableCoil(id = "stage5-coil4", position = NormalizedPoint(0.66f, 0.28f), radius = 0.062f),
            CableCoil(id = "stage5-coil5", position = NormalizedPoint(0.78f, 0.66f), radius = 0.062f)
        ),
        blades = listOf(
            CableBlade(id = "stage5-blade1", position = NormalizedPoint(0.28f, 0.44f), radius = 0.052f),
            CableBlade(id = "stage5-blade2", position = NormalizedPoint(0.44f, 0.52f), radius = 0.056f),
            CableBlade(id = "stage5-blade3", position = NormalizedPoint(0.60f, 0.52f), radius = 0.056f),
            CableBlade(id = "stage5-blade4", position = NormalizedPoint(0.74f, 0.46f), radius = 0.052f)
        ),
        insulators = listOf(
            CableInsulator(id = "stage5-insulator1", position = NormalizedPoint(0.48f, 0.58f), radius = 0.050f),
            CableInsulator(id = "stage5-insulator2", position = NormalizedPoint(0.64f, 0.24f), radius = 0.048f)
        )
    )
)
