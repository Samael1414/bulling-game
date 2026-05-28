package com.example.bullynggame.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun BoltWithRotatingNut(
    progress: Int,
    maxProgress: Int
) {
    val safeMaxProgress = maxProgress.coerceAtLeast(1)
    val safeProgress = progress.coerceIn(0, safeMaxProgress)

    val progressFraction = safeProgress / safeMaxProgress.toFloat()
    val nutRotation = safeProgress * 12f

    Canvas(
        modifier = Modifier.size(280.dp)
    ) {
        val canvasWidth = size.width
        val canvasHeight = size.height
        val unit = min(canvasWidth, canvasHeight)

        val centerX = canvasWidth / 2f

        val boltWidth = unit * 0.15f
        val boltLeft = centerX - boltWidth / 2f
        val boltTop = unit * 0.08f
        val boltBottom = unit * 0.90f

        val nutRadius = unit * 0.24f
        val nutHeight = unit * 0.18f

        val nutStartY = unit * 0.66f
        val nutEndY = unit * 0.24f
        val nutCenterY = nutStartY - (nutStartY - nutEndY) * progressFraction

        drawRoundRect(
            color = Color(0xFF303030),
            topLeft = Offset(boltLeft, boltTop),
            size = Size(boltWidth, boltBottom - boltTop),
            cornerRadius = CornerRadius(boltWidth / 2f, boltWidth / 2f)
        )

        var threadY = boltTop + unit * 0.03f
        while (threadY < boltBottom - unit * 0.02f) {
            drawLine(
                color = Color(0xFF8F8F8F),
                start = Offset(boltLeft + boltWidth * 0.10f, threadY),
                end = Offset(boltLeft + boltWidth * 0.90f, threadY + unit * 0.035f),
                strokeWidth = unit * 0.011f,
                cap = StrokeCap.Round
            )

            threadY += unit * 0.055f
        }

        drawRoundRect(
            color = Color(0xFF202020),
            topLeft = Offset(centerX - unit * 0.26f, boltBottom - unit * 0.01f),
            size = Size(unit * 0.52f, unit * 0.09f),
            cornerRadius = CornerRadius(unit * 0.025f, unit * 0.025f)
        )

        drawOval(
            color = Color(0x55000000),
            topLeft = Offset(
                centerX - nutRadius * 0.85f,
                nutCenterY + nutHeight * 0.36f
            ),
            size = Size(
                nutRadius * 1.7f,
                nutHeight * 0.55f
            )
        )

        rotate(
            degrees = nutRotation,
            pivot = Offset(centerX, nutCenterY)
        ) {
            val outerHex = hexagonPath(
                centerX = centerX,
                centerY = nutCenterY,
                radius = nutRadius
            )

            val innerHex = hexagonPath(
                centerX = centerX,
                centerY = nutCenterY,
                radius = nutRadius * 0.70f
            )

            drawPath(
                path = hexagonPath(
                    centerX = centerX + unit * 0.015f,
                    centerY = nutCenterY + unit * 0.018f,
                    radius = nutRadius
                ),
                color = Color(0xFF263238)
            )

            drawPath(
                path = outerHex,
                color = Color(0xFFC6D1D5)
            )

            drawPath(
                path = innerHex,
                color = Color(0xFF81959C)
            )

            drawPath(
                path = outerHex,
                color = Color(0xFFEAF4F6),
                style = Stroke(width = unit * 0.014f)
            )

            drawCircle(
                color = Color(0xFF101010),
                radius = nutRadius * 0.32f,
                center = Offset(centerX, nutCenterY)
            )

            drawCircle(
                color = Color(0xFF303030),
                radius = nutRadius * 0.22f,
                center = Offset(centerX, nutCenterY)
            )

            drawLine(
                color = Color.White,
                start = Offset(
                    centerX - nutRadius * 0.42f,
                    nutCenterY - nutRadius * 0.42f
                ),
                end = Offset(
                    centerX + nutRadius * 0.04f,
                    nutCenterY - nutRadius * 0.58f
                ),
                strokeWidth = unit * 0.014f,
                cap = StrokeCap.Round
            )
        }

        drawRoundRect(
            color = Color(0xFF303030),
            topLeft = Offset(centerX - boltWidth * 0.35f, nutCenterY - nutRadius * 0.20f),
            size = Size(boltWidth * 0.70f, nutRadius * 0.40f),
            cornerRadius = CornerRadius(boltWidth * 0.30f, boltWidth * 0.30f)
        )

        drawLine(
            color = Color(0xFF8F8F8F),
            start = Offset(centerX - boltWidth * 0.24f, nutCenterY - nutRadius * 0.12f),
            end = Offset(centerX + boltWidth * 0.24f, nutCenterY + nutRadius * 0.06f),
            strokeWidth = unit * 0.008f,
            cap = StrokeCap.Round
        )
    }
}

private fun hexagonPath(
    centerX: Float,
    centerY: Float,
    radius: Float
): Path {
    val path = Path()

    for (i in 0 until 6) {
        val angle = PI / 6.0 + i * PI / 3.0
        val x = centerX + cos(angle).toFloat() * radius
        val y = centerY + sin(angle).toFloat() * radius

        if (i == 0) {
            path.moveTo(x, y)
        } else {
            path.lineTo(x, y)
        }
    }

    path.close()
    return path
}