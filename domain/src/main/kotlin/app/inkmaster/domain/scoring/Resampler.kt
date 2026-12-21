package app.inkmaster.domain.scoring

import app.inkmaster.domain.stroke.Point
import app.inkmaster.domain.stroke.distance

object Resampler {
    /** Resamples a polyline to [count] points evenly spaced by arc length. */
    fun resample(points: List<Point>, count: Int = 32): List<Point> {
        require(count >= 2) { "count must be at least 2" }
        require(points.isNotEmpty()) { "points must not be empty" }
        require(points.all { it.isFinite() }) { "points contain a non-finite value" }
        if (points.size == 1) return List(count) { points[0] }

        val cumulative = FloatArray(points.size)
        for (i in 1 until points.size) {
            cumulative[i] = cumulative[i - 1] + distance(points[i - 1], points[i])
        }
        val total = cumulative.last()
        if (total <= 1e-6f) return List(count) { points[0] }

        val out = ArrayList<Point>(count)
        var segment = 0
        for (i in 0 until count) {
            val target = total * i / (count - 1)
            while (segment < points.size - 2 && cumulative[segment + 1] < target) segment++
            val segStart = cumulative[segment]
            val segLen = cumulative[segment + 1] - segStart
            val t = if (segLen <= 1e-9f) 0f else ((target - segStart) / segLen).coerceIn(0f, 1f)
            val a = points[segment]
            val b = points[segment + 1]
            out.add(Point(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t))
        }
        return out
    }
}
