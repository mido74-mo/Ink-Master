package app.inkmaster.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.inkmaster.domain.stroke.Point
import app.inkmaster.practice.Calibration
import app.inkmaster.ui.theme.LocalInkColors
import app.inkmaster.ui.theme.Radius
import kotlin.math.min

/**
 * Square tracing pad used for device calibration during onboarding and from
 * Settings. The learner traces the horizontal line first, then the vertical
 * line; both guides span 0.25..0.75 on their axis (centre 0.5, span 0.5).
 * Points are collected in raw unit-box coordinates so [Calibration.fromTrace]
 * can correct for how the screen reads touch.
 */
@Composable
fun CalibrationCross(
    strokes: List<List<Point>>,
    onStroke: (List<Point>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = LocalInkColors.current
    var active by remember { mutableStateOf<List<Point>>(emptyList()) }
    val currentOnStroke by rememberUpdatedState(onStroke)
    val shape = RoundedCornerShape(Radius.lg)

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val side = min(maxWidth.value, 360f).dp
        Box(
            modifier = Modifier
                .size(side)
                .clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.borderStrong, shape)
                .semantics {
                    contentDescription =
                        "Calibration pad. Trace the horizontal line from left to right, then the vertical line from top to bottom."
                }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val points = ArrayList<Point>()
                        fun add(x: Float, y: Float) {
                            val p = Point((x / w).coerceIn(0f, 1f), (y / h).coerceIn(0f, 1f))
                            if (points.isEmpty() || points.last() != p) points.add(p)
                        }
                        add(down.position.x, down.position.y)
                        active = points.toList()
                        down.consume()
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            add(change.position.x, change.position.y)
                            active = points.toList()
                            change.consume()
                        }
                        active = emptyList()
                        if (points.size >= 2) currentOnStroke(points.toList())
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize().padding(0.dp)) {
                drawCrossGuide(colors.accent)
                strokes.forEach { drawUnitStroke(it, colors.onAccentSoft, 0.03f) }
                if (active.isNotEmpty()) drawUnitStroke(active, colors.ink, 0.03f)
            }
        }
    }
}

private fun DrawScope.drawCrossGuide(accent: Color) {
    val w = size.width
    val h = size.height
    val lineColor = accent.copy(alpha = 0.65f)
    val dash = 10.dp.toPx()
    val gap = 8.dp.toPx()
    // Horizontal guide y = 0.5 across x 0.25..0.75
    drawDashedLine(
        color = lineColor,
        start = Offset(w * 0.25f, h * 0.5f),
        end = Offset(w * 0.75f, h * 0.5f),
        dash = dash,
        gap = gap,
        strokeWidth = 2.dp.toPx()
    )
    // Vertical guide x = 0.5 across y 0.25..0.75
    drawDashedLine(
        color = lineColor,
        start = Offset(w * 0.5f, h * 0.25f),
        end = Offset(w * 0.5f, h * 0.75f),
        dash = dash,
        gap = gap,
        strokeWidth = 2.dp.toPx()
    )
    // Start dots: left end of the horizontal line, top end of the vertical line.
    drawCircle(accent, radius = 6.dp.toPx(), center = Offset(w * 0.25f, h * 0.5f))
    drawCircle(accent, radius = 6.dp.toPx(), center = Offset(w * 0.5f, h * 0.25f))
    // Arrowheads showing the tracing direction.
    drawArrowHead(accent, Offset(w * 0.75f, h * 0.5f), horizontal = true)
    drawArrowHead(accent, Offset(w * 0.5f, h * 0.75f), horizontal = false)
}

private fun DrawScope.drawArrowHead(color: Color, tip: Offset, horizontal: Boolean) {
    val s = 7.dp.toPx()
    val path = Path().apply {
        moveTo(tip.x, tip.y)
        if (horizontal) {
            lineTo(tip.x - s, tip.y - s * 0.7f)
            lineTo(tip.x - s, tip.y + s * 0.7f)
        } else {
            lineTo(tip.x - s * 0.7f, tip.y - s)
            lineTo(tip.x + s * 0.7f, tip.y - s)
        }
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawDashedLine(
    color: Color,
    start: Offset,
    end: Offset,
    dash: Float,
    gap: Float,
    strokeWidth: Float
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val length = kotlin.math.hypot(dx, dy)
    if (length <= 0f) return
    val ux = dx / length
    val uy = dy / length
    var travelled = 0f
    while (travelled < length) {
        val segEnd = min(travelled + dash, length)
        drawLine(
            color = color,
            start = Offset(start.x + ux * travelled, start.y + uy * travelled),
            end = Offset(start.x + ux * segEnd, start.y + uy * segEnd),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        travelled += dash + gap
    }
}

/** Draws a polyline given in unit-box coordinates (0..1) with a round cap/join. */
fun DrawScope.drawUnitStroke(
    points: List<Point>,
    color: Color,
    widthFraction: Float
) {
    if (points.isEmpty()) return
    val sw = size.width * widthFraction
    if (points.size == 1) {
        drawCircle(color, radius = sw / 2f, center = Offset(points[0].x * size.width, points[0].y * size.height))
        return
    }
    val path = Path().apply {
        moveTo(points[0].x * size.width, points[0].y * size.height)
        for (i in 1 until points.size) {
            lineTo(points[i].x * size.width, points[i].y * size.height)
        }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
