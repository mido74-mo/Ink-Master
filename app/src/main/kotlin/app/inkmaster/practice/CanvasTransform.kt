package app.inkmaster.practice

import app.inkmaster.domain.stroke.Point
import kotlin.math.abs

data class PxPoint(val x: Float, val y: Float)

/**
 * Per-device touch correction measured on the calibration cross. A raw touch point
 * (unit box) is mapped to `(raw - centre - offset) / scale + centre`, then clamped.
 */
data class Calibration(
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scale: Float = 1f
) {
    init {
        require(offsetX.isFinite() && offsetY.isFinite()) { "Calibration offset must be finite" }
        require(scale.isFinite() && scale > 0f) { "Calibration scale must be positive" }
    }

    val isDefault: Boolean get() = offsetX == 0f && offsetY == 0f && scale == 1f

    fun correct(raw: Point): Point {
        val x = (raw.x - 0.5f - offsetX) / scale + 0.5f
        val y = (raw.y - 0.5f - offsetY) / scale + 0.5f
        return Point(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
    }

    companion object {
        val DEFAULT = Calibration()
        const val TRACE_MIN: Float = 0.25f
        const val TRACE_MAX: Float = 0.75f

        /**
         * Derives a correction from the learner tracing the calibration cross, which
         * spans TRACE_MIN..TRACE_MAX on both axes (centre 0.5, span 0.5). Returns null
         * when the trace is too small or malformed to be trusted.
         */
        fun fromTrace(strokes: List<List<Point>>): Calibration? {
            val points = strokes.flatten().filter { it.isFinite() }
            if (points.size < 8) return null
            val minX = points.minOf { it.x }
            val maxX = points.maxOf { it.x }
            val minY = points.minOf { it.y }
            val maxY = points.maxOf { it.y }
            val spanX = maxX - minX
            val spanY = maxY - minY
            if (spanX < 0.15f || spanY < 0.15f) return null
            val centerX = (minX + maxX) / 2f
            val centerY = (minY + maxY) / 2f
            val measuredSpan = (spanX + spanY) / 2f
            val expectedSpan = TRACE_MAX - TRACE_MIN
            val scale = (measuredSpan / expectedSpan).coerceIn(0.75f, 1.3f)
            val offsetX = (centerX - 0.5f).coerceIn(-0.15f, 0.15f)
            val offsetY = (centerY - 0.5f).coerceIn(-0.15f, 0.15f)
            if (abs(offsetX) < 0.005f && abs(offsetY) < 0.005f && abs(scale - 1f) < 0.02f) return DEFAULT
            return Calibration(offsetX, offsetY, scale)
        }
    }
}

/** Converts between canvas pixels and the unit writing box. */
class CanvasTransform(
    val sizePx: Float,
    val calibration: Calibration = Calibration.DEFAULT
) {
    init {
        require(sizePx > 0f && sizePx.isFinite()) { "Canvas size must be positive" }
    }

    fun touchToUnit(px: Float, py: Float): Point {
        if (!px.isFinite() || !py.isFinite()) return Point(0.5f, 0.5f)
        return calibration.correct(Point(px / sizePx, py / sizePx))
    }

    fun unitToPx(p: Point): PxPoint = PxPoint(p.x * sizePx, p.y * sizePx)

    fun strokeWidth(unitFraction: Float = DEFAULT_STROKE_FRACTION): Float = sizePx * unitFraction

    fun clamp(p: Point): Point = Point(p.x.coerceIn(0f, 1f), p.y.coerceIn(0f, 1f))

    companion object {
        const val DEFAULT_STROKE_FRACTION: Float = 0.03f
        const val GHOST_STROKE_FRACTION: Float = 0.028f
        const val GUIDE_STROKE_FRACTION: Float = 0.031f
    }
}
