package app.inkmaster.practice

import app.inkmaster.domain.stroke.Point
import app.inkmaster.domain.stroke.distance
import kotlin.math.hypot

/** Small pure geometry helpers for drawing progress along a stroke polyline. */
object PathGeometry {
    /** Returns the polyline prefix covering [fraction] (0..1) of the total arc length. */
    fun partialPolyline(points: List<Point>, fraction: Float): List<Point> {
        if (points.isEmpty() || fraction <= 0f) return emptyList()
        if (fraction >= 1f || points.size == 1) return points
        var total = 0f
        for (i in 1 until points.size) total += distance(points[i - 1], points[i])
        if (total <= 0f) return listOf(points.first())
        val target = total * fraction
        val out = ArrayList<Point>()
        out.add(points.first())
        var travelled = 0f
        for (i in 1 until points.size) {
            val a = points[i - 1]
            val b = points[i]
            val seg = distance(a, b)
            if (travelled + seg >= target && seg > 0f) {
                val t = ((target - travelled) / seg).coerceIn(0f, 1f)
                out.add(Point(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t))
                return out
            }
            if (seg > 0f) {
                out.add(b)
                travelled += seg
            }
        }
        return out
    }

    /** Approximate length of a polyline in unit-box units. */
    fun length(points: List<Point>): Float {
        var total = 0f
        for (i in 1 until points.size) total += hypot(points[i].x - points[i - 1].x, points[i].y - points[i - 1].y)
        return total
    }
}
