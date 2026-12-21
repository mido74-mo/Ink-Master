package app.inkmaster.domain.stroke

import kotlin.math.hypot

/** A point in the unit writing box (0..1, origin top-left). */
data class Point(val x: Float, val y: Float) {
    fun isFinite(): Boolean = x.isFinite() && y.isFinite()
}

fun distance(a: Point, b: Point): Float = hypot(a.x - b.x, a.y - b.y)

/** A stroke drawn by the learner, in unit-box coordinates. */
data class Stroke(val points: List<Point>) {
    init {
        require(points.isNotEmpty()) { "A stroke needs at least one point" }
        require(points.all { it.isFinite() }) { "Stroke contains a non-finite point" }
    }

    fun reversed(): Stroke = Stroke(points.reversed())

    fun arcLength(): Float {
        var total = 0f
        for (i in 1 until points.size) total += distance(points[i - 1], points[i])
        return total
    }
}

/** An expected stroke in unit-box coordinates, ordered by [index] (0-based). */
data class ExpectedStroke(val index: Int, val points: List<Point>) {
    init {
        require(points.isNotEmpty()) { "Expected stroke $index has no points" }
        require(points.all { it.isFinite() }) { "Expected stroke $index has a non-finite point" }
    }
}

data class NormalizedPath(val points: List<Point>, val clamped: Boolean, val outOfRange: Boolean)

/** A path authored in a square source box (Make Me a Hanzi / KanjiVG style). */
data class StrokePath(val points: List<Point>, val sourceSize: Float = 1024f) {
    init {
        require(sourceSize > 0f) { "sourceSize must be positive" }
        require(points.isNotEmpty()) { "StrokePath needs at least one point" }
        require(points.all { it.isFinite() }) { "StrokePath contains a non-finite point" }
    }

    /** Maps source coordinates into 0..1. Points outside the box are clamped and flagged. */
    fun normalized(): NormalizedPath {
        var outOfRange = false
        var clamped = false
        val mapped = points.map { p ->
            val nx = p.x / sourceSize
            val ny = p.y / sourceSize
            if (nx < 0f || nx > 1f || ny < 0f || ny > 1f) outOfRange = true
            val cx = nx.coerceIn(0f, 1f)
            val cy = ny.coerceIn(0f, 1f)
            if (cx != nx || cy != ny) clamped = true
            Point(cx, cy)
        }
        return NormalizedPath(mapped, clamped, outOfRange)
    }
}
