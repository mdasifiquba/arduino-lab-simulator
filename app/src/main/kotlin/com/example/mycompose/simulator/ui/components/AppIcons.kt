package com.example.mycompose.simulator.ui.components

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

enum class AppIconType {
    BACK,
    SEARCH,
    SETTINGS,
    HEART_FILLED,
    HEART_OUTLINE,
    CHECK_CIRCLE,
    PLAY,
    STOP,
    PAUSE,
    RESTART,
    ADD,
    MORE_VERT,
    ROTATE,
    COPY,
    DELETE,
    HELP,
    CLOSE,
    WIRE,
    FIT,
    CHEVRON_RIGHT,
    CHEVRON_UP,
    CHEVRON_DOWN,
    TRASH,
    CONTENTS,
    CODE,
    TERMINAL,
    CHIP,
    SEND,
    WRENCH,
    BOOKMARK
}

@Composable
fun AppIcon(
    type: AppIconType,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (type) {
            AppIconType.BACK -> {
                val p = Path().apply {
                    moveTo(w * 0.8f, h * 0.5f)
                    lineTo(w * 0.22f, h * 0.5f)
                    moveTo(w * 0.48f, h * 0.24f)
                    lineTo(w * 0.22f, h * 0.5f)
                    lineTo(w * 0.48f, h * 0.76f)
                }
                drawPath(p, tint, style = stroke)
            }
            AppIconType.SEARCH -> {
                drawCircle(tint, radius = w * 0.28f, center = Offset(w * 0.42f, h * 0.42f), style = stroke)
                drawLine(tint, Offset(w * 0.62f, h * 0.62f), Offset(w * 0.84f, h * 0.84f), strokeWidth = w * 0.1f, cap = StrokeCap.Round)
            }
            AppIconType.SETTINGS -> {
                drawCircle(tint, radius = w * 0.16f, style = stroke)
                drawCircle(tint, radius = w * 0.34f, style = Stroke(width = w * 0.09f))
                for (i in 0 until 8) {
                    val a = i * Math.PI / 4.0
                    val x1 = w * 0.5f + (w * 0.33f) * kotlin.math.cos(a).toFloat()
                    val y1 = h * 0.5f + (h * 0.33f) * kotlin.math.sin(a).toFloat()
                    val x2 = w * 0.5f + (w * 0.44f) * kotlin.math.cos(a).toFloat()
                    val y2 = h * 0.5f + (h * 0.44f) * kotlin.math.sin(a).toFloat()
                    drawLine(tint, Offset(x1, y1), Offset(x2, y2), strokeWidth = w * 0.1f, cap = StrokeCap.Round)
                }
            }
            AppIconType.HEART_FILLED, AppIconType.HEART_OUTLINE -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.82f)
                    cubicTo(w * 0.12f, h * 0.55f, w * 0.12f, h * 0.22f, w * 0.33f, h * 0.20f)
                    cubicTo(w * 0.44f, h * 0.19f, w * 0.5f, h * 0.28f, w * 0.5f, h * 0.32f)
                    cubicTo(w * 0.5f, h * 0.28f, w * 0.56f, h * 0.19f, w * 0.67f, h * 0.20f)
                    cubicTo(w * 0.88f, h * 0.22f, w * 0.88f, h * 0.55f, w * 0.5f, h * 0.82f)
                    close()
                }
                if (type == AppIconType.HEART_FILLED) drawPath(p, tint)
                else drawPath(p, tint, style = stroke)
            }
            AppIconType.CHECK_CIRCLE -> {
                drawCircle(tint, radius = w * 0.40f, style = stroke)
                val p = Path().apply {
                    moveTo(w * 0.31f, h * 0.51f)
                    lineTo(w * 0.45f, h * 0.65f)
                    lineTo(w * 0.70f, h * 0.36f)
                }
                drawPath(p, tint, style = stroke)
            }
            AppIconType.PLAY -> {
                val p = Path().apply {
                    moveTo(w * 0.28f, h * 0.20f)
                    lineTo(w * 0.82f, h * 0.50f)
                    lineTo(w * 0.28f, h * 0.80f)
                    close()
                }
                drawPath(p, tint)
            }
            AppIconType.STOP -> {
                drawRoundRect(
                    tint,
                    topLeft = Offset(w * 0.25f, h * 0.25f),
                    size = Size(w * 0.5f, h * 0.5f),
                    cornerRadius = CornerRadius(w * 0.08f)
                )
            }
            AppIconType.PAUSE -> {
                drawRoundRect(tint, Offset(w * 0.27f, h * 0.22f), Size(w * 0.16f, h * 0.56f), CornerRadius(w * 0.05f))
                drawRoundRect(tint, Offset(w * 0.57f, h * 0.22f), Size(w * 0.16f, h * 0.56f), CornerRadius(w * 0.05f))
            }
            AppIconType.RESTART -> {
                drawArc(
                    tint,
                    startAngle = -55f,
                    sweepAngle = 285f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.18f),
                    size = Size(w * 0.64f, h * 0.64f),
                    style = stroke
                )
                val p = Path().apply {
                    moveTo(w * 0.60f, h * 0.16f)
                    lineTo(w * 0.78f, h * 0.28f)
                    lineTo(w * 0.56f, h * 0.36f)
                }
                drawPath(p, tint, style = stroke)
            }
            AppIconType.ADD -> {
                drawLine(tint, Offset(w * 0.5f, h * 0.2f), Offset(w * 0.5f, h * 0.8f), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.2f, h * 0.5f), Offset(w * 0.8f, h * 0.5f), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
            }
            AppIconType.MORE_VERT -> {
                drawCircle(tint, w * 0.075f, Offset(w * 0.5f, h * 0.24f))
                drawCircle(tint, w * 0.075f, Offset(w * 0.5f, h * 0.50f))
                drawCircle(tint, w * 0.075f, Offset(w * 0.5f, h * 0.76f))
            }
            AppIconType.ROTATE -> {
                drawArc(
                    tint,
                    startAngle = 20f,
                    sweepAngle = 280f,
                    useCenter = false,
                    topLeft = Offset(w * 0.2f, h * 0.2f),
                    size = Size(w * 0.6f, h * 0.6f),
                    style = stroke
                )
                val p = Path().apply {
                    moveTo(w * 0.66f, h * 0.16f)
                    lineTo(w * 0.80f, h * 0.30f)
                    lineTo(w * 0.62f, h * 0.34f)
                }
                drawPath(p, tint, style = stroke)
            }
            AppIconType.COPY -> {
                drawRoundRect(tint, Offset(w * 0.34f, h * 0.18f), Size(w * 0.46f, h * 0.54f), CornerRadius(w * 0.07f), style = stroke)
                drawRoundRect(tint, Offset(w * 0.20f, h * 0.32f), Size(w * 0.46f, h * 0.54f), CornerRadius(w * 0.07f), style = stroke)
            }
            AppIconType.DELETE, AppIconType.TRASH -> {
                drawLine(tint, Offset(w * 0.22f, h * 0.28f), Offset(w * 0.78f, h * 0.28f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.38f, h * 0.18f), Offset(w * 0.62f, h * 0.18f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                drawRoundRect(tint, Offset(w * 0.28f, h * 0.28f), Size(w * 0.44f, h * 0.54f), CornerRadius(w * 0.06f), style = stroke)
                drawLine(tint, Offset(w * 0.42f, h * 0.42f), Offset(w * 0.42f, h * 0.68f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.58f, h * 0.42f), Offset(w * 0.58f, h * 0.68f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
            }
            AppIconType.HELP -> {
                drawCircle(tint, w * 0.40f, style = stroke)
                val p = Path().apply {
                    moveTo(w * 0.38f, h * 0.37f)
                    cubicTo(w * 0.38f, h * 0.26f, w * 0.62f, h * 0.26f, w * 0.62f, h * 0.39f)
                    cubicTo(w * 0.62f, h * 0.47f, w * 0.50f, h * 0.49f, w * 0.50f, h * 0.57f)
                }
                drawPath(p, tint, style = stroke)
                drawCircle(tint, w * 0.05f, Offset(w * 0.5f, h * 0.70f))
            }
            AppIconType.CLOSE -> {
                drawLine(tint, Offset(w * 0.24f, h * 0.24f), Offset(w * 0.76f, h * 0.76f), strokeWidth = w * 0.1f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.76f, h * 0.24f), Offset(w * 0.24f, h * 0.76f), strokeWidth = w * 0.1f, cap = StrokeCap.Round)
            }
            AppIconType.WIRE -> {
                val p = Path().apply {
                    moveTo(w * 0.20f, h * 0.75f)
                    cubicTo(w * 0.20f, h * 0.30f, w * 0.80f, h * 0.70f, w * 0.80f, h * 0.25f)
                }
                drawPath(p, tint, style = stroke)
                drawCircle(tint, w * 0.09f, Offset(w * 0.20f, h * 0.75f))
                drawCircle(tint, w * 0.09f, Offset(w * 0.80f, h * 0.25f))
            }
            AppIconType.FIT -> {
                val s = w * 0.22f
                // 4 corners
                drawLine(tint, Offset(w * 0.16f, h * 0.16f), Offset(w * 0.16f + s, h * 0.16f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.16f, h * 0.16f), Offset(w * 0.16f, h * 0.16f + s), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.84f, h * 0.16f), Offset(w * 0.84f - s, h * 0.16f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.84f, h * 0.16f), Offset(w * 0.84f, h * 0.16f + s), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.16f, h * 0.84f), Offset(w * 0.16f + s, h * 0.84f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.16f, h * 0.84f), Offset(w * 0.16f, h * 0.84f - s), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.84f, h * 0.84f), Offset(w * 0.84f - s, h * 0.84f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.84f, h * 0.84f), Offset(w * 0.84f, h * 0.84f - s), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
            }
            AppIconType.CHEVRON_RIGHT -> {
                val p = Path().apply {
                    moveTo(w * 0.36f, h * 0.24f)
                    lineTo(w * 0.64f, h * 0.50f)
                    lineTo(w * 0.36f, h * 0.76f)
                }
                drawPath(p, tint, style = stroke)
            }
            AppIconType.CHEVRON_UP -> {
                val p = Path().apply {
                    moveTo(w * 0.24f, h * 0.62f)
                    lineTo(w * 0.50f, h * 0.36f)
                    lineTo(w * 0.76f, h * 0.62f)
                }
                drawPath(p, tint, style = stroke)
            }
            AppIconType.CHEVRON_DOWN -> {
                val p = Path().apply {
                    moveTo(w * 0.24f, h * 0.38f)
                    lineTo(w * 0.50f, h * 0.64f)
                    lineTo(w * 0.76f, h * 0.38f)
                }
                drawPath(p, tint, style = stroke)
            }
            AppIconType.CONTENTS -> {
                drawRoundRect(tint, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f), CornerRadius(w * 0.08f), style = stroke)
                drawLine(tint, Offset(w * 0.32f, h * 0.36f), Offset(w * 0.68f, h * 0.36f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.32f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.32f, h * 0.64f), Offset(w * 0.54f, h * 0.64f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
            }
            AppIconType.CODE -> {
                val p = Path().apply {
                    moveTo(w * 0.34f, h * 0.30f)
                    lineTo(w * 0.16f, h * 0.50f)
                    lineTo(w * 0.34f, h * 0.70f)
                    moveTo(w * 0.66f, h * 0.30f)
                    lineTo(w * 0.84f, h * 0.50f)
                    lineTo(w * 0.66f, h * 0.70f)
                    moveTo(w * 0.56f, h * 0.24f)
                    lineTo(w * 0.44f, h * 0.76f)
                }
                drawPath(p, tint, style = stroke)
            }
            AppIconType.TERMINAL -> {
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.20f), Size(w * 0.72f, h * 0.60f), CornerRadius(w * 0.08f), style = stroke)
                val p = Path().apply {
                    moveTo(w * 0.28f, h * 0.38f)
                    lineTo(w * 0.42f, h * 0.50f)
                    lineTo(w * 0.28f, h * 0.62f)
                    moveTo(w * 0.50f, h * 0.62f)
                    lineTo(w * 0.70f, h * 0.62f)
                }
                drawPath(p, tint, style = stroke)
            }
            AppIconType.CHIP -> {
                drawRoundRect(tint, Offset(w * 0.26f, h * 0.26f), Size(w * 0.48f, h * 0.48f), CornerRadius(w * 0.07f), style = stroke)
                for (i in 0..2) {
                    val o = w * (0.35f + i * 0.15f)
                    drawLine(tint, Offset(o, h * 0.13f), Offset(o, h * 0.26f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(o, h * 0.74f), Offset(o, h * 0.87f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.13f, o), Offset(w * 0.26f, o), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.74f, o), Offset(w * 0.87f, o), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                }
            }
            AppIconType.SEND -> {
                val p = Path().apply {
                    moveTo(w * 0.18f, h * 0.24f)
                    lineTo(w * 0.84f, h * 0.50f)
                    lineTo(w * 0.18f, h * 0.76f)
                    lineTo(w * 0.30f, h * 0.50f)
                    close()
                }
                drawPath(p, tint)
            }
            AppIconType.WRENCH -> {
                drawLine(tint, Offset(w * 0.24f, h * 0.76f), Offset(w * 0.62f, h * 0.38f), strokeWidth = w * 0.12f, cap = StrokeCap.Round)
                drawCircle(tint, w * 0.18f, Offset(w * 0.68f, h * 0.32f), style = stroke)
            }
            AppIconType.BOOKMARK -> {
                val p = Path().apply {
                    moveTo(w * 0.26f, h * 0.18f)
                    lineTo(w * 0.74f, h * 0.18f)
                    lineTo(w * 0.74f, h * 0.84f)
                    lineTo(w * 0.50f, h * 0.66f)
                    lineTo(w * 0.26f, h * 0.84f)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }
        }
    }
}
