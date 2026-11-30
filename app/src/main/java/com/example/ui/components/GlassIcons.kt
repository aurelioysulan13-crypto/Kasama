package com.example.ui.components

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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.navigation.KasamaTab

@Composable
fun KasamaTabIcon(
    tab: KasamaTab,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    strokeWidth: Dp = 1.9.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = Stroke(
            width = strokeWidth.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val w = this.size.width
        val h = this.size.height

        when (tab) {
            KasamaTab.TODAY -> {
                // Rounded day card with two top rings and a centered focus dot
                val left = w * 0.14f
                val top = h * 0.22f
                val boxW = w * 0.72f
                val boxH = h * 0.64f
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(left, top),
                    size = Size(boxW, boxH),
                    cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
                    style = stroke
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.34f, h * 0.12f),
                    end = Offset(w * 0.34f, h * 0.28f),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.66f, h * 0.12f),
                    end = Offset(w * 0.66f, h * 0.28f),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = tint,
                    radius = w * 0.12f,
                    center = Offset(w * 0.50f, h * 0.56f),
                    style = stroke
                )
            }

            KasamaTab.SCHEDULE -> {
                // Clock / timetable outline
                val radius = w * 0.38f
                drawCircle(
                    color = tint,
                    radius = radius,
                    center = Offset(w * 0.50f, h * 0.50f),
                    style = stroke
                )
                val hands = Path().apply {
                    moveTo(w * 0.50f, h * 0.30f)
                    lineTo(w * 0.50f, h * 0.52f)
                    lineTo(w * 0.65f, h * 0.60f)
                }
                drawPath(path = hands, color = tint, style = stroke)
            }

            KasamaTab.TASKS -> {
                // Rounded square with checkmark
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.14f),
                    size = Size(w * 0.72f, h * 0.72f),
                    cornerRadius = CornerRadius(w * 0.20f, w * 0.20f),
                    style = stroke
                )
                val check = Path().apply {
                    moveTo(w * 0.33f, h * 0.52f)
                    lineTo(w * 0.46f, h * 0.65f)
                    lineTo(w * 0.69f, h * 0.39f)
                }
                drawPath(path = check, color = tint, style = stroke)
            }

            KasamaTab.NOTES -> {
                // Notebook sheet with lines
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.18f, h * 0.13f),
                    size = Size(w * 0.64f, h * 0.74f),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                    style = stroke
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.33f, h * 0.36f),
                    end = Offset(w * 0.67f, h * 0.36f),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.33f, h * 0.52f),
                    end = Offset(w * 0.67f, h * 0.52f),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.33f, h * 0.68f),
                    end = Offset(w * 0.54f, h * 0.68f),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round
                )
            }

            KasamaTab.MORE -> {
                // 2x2 rounded grid
                val cellSize = w * 0.28f
                val corner = CornerRadius(w * 0.09f, w * 0.09f)
                val positions = listOf(
                    Offset(w * 0.16f, h * 0.16f),
                    Offset(w * 0.56f, h * 0.16f),
                    Offset(w * 0.16f, h * 0.56f),
                    Offset(w * 0.56f, h * 0.56f)
                )
                positions.forEach { topLeft ->
                    drawRoundRect(
                        color = tint,
                        topLeft = topLeft,
                        size = Size(cellSize, cellSize),
                        cornerRadius = corner,
                        style = stroke
                    )
                }
            }
        }
    }
}
