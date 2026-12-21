package app.inkmaster.domain

import app.inkmaster.domain.stroke.ExpectedStroke
import app.inkmaster.domain.stroke.Point
import app.inkmaster.domain.stroke.Stroke
import kotlin.math.PI
import kotlin.math.sin

object Fixtures {
    fun line(x0: Float, y0: Float, x1: Float, y1: Float, steps: Int = 16): List<Point> =
        (0..steps).map { i ->
            val t = i.toFloat() / steps
            Point(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t)
        }

    fun horizontal(len: Float = 0.6f, y: Float = 0.5f, steps: Int = 16): List<Point> =
        line(0.2f, y, 0.2f + len, y, steps)

    fun vertical(len: Float = 0.6f, x: Float = 0.5f, steps: Int = 16): List<Point> =
        line(x, 0.2f, x, 0.2f + len, steps)

    fun noisy(points: List<Point>, amplitude: Float = 0.006f): List<Point> =
        points.mapIndexed { i, p ->
            Point(p.x, p.y + amplitude * sin(i * 2.0 * PI / (points.size - 1)).toFloat())
        }

    fun shifted(points: List<Point>, dx: Float, dy: Float): List<Point> =
        points.map { Point(it.x + dx, it.y + dy) }

    fun expected(vararg strokes: List<Point>): List<ExpectedStroke> =
        strokes.mapIndexed { i, pts -> ExpectedStroke(i, pts) }

    fun stroke(points: List<Point>): Stroke = Stroke(points)
}
