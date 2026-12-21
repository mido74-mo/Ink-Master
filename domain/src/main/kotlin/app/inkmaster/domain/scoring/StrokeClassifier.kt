package app.inkmaster.domain.scoring

import app.inkmaster.domain.stroke.Point
import app.inkmaster.domain.stroke.distance
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp

object StrokeClassifier {

    fun classify(user: List<Point>, expected: List<Point>, config: ScoringConfig): StrokeScore {
        require(user.isNotEmpty() && expected.isNotEmpty()) { "Both strokes must have points" }
        val u = Resampler.resample(user, config.resampleCount)
        val e = Resampler.resample(expected, config.resampleCount)

        val dtw = Dtw.distance(u, e, config.dtwWindow)
        val shape = gaussian(dtw, config.shapeSigma)
        val start = gaussian(distance(u.first(), e.first()), config.endpointSigma)
        val end = gaussian(distance(u.last(), e.last()), config.endpointSigma)
        val position = gaussian(centroidDistance(u, e), config.positionSigma)
        val direction = gaussian(angleDifference(u, e), config.directionSigma)
        val turn = gaussian(turnProfileDifference(u, e), config.turnSigma)

        val total = (
            config.weightShape * shape +
            config.weightDirection * direction +
            config.weightStart * start +
            config.weightEnd * end +
            config.weightPosition * position +
            config.weightTurn * turn
            ).coerceIn(0f, 100f)

        val correct = total >= config.passThreshold
        val reason = if (correct) null else {
            // A stroke drawn backwards has low forward shape match but matches the
            // reversed guide closely. Use that to tell direction errors apart from
            // genuinely different shapes.
            val reversedShape = gaussian(
                Dtw.distance(u, e.reversed(), config.dtwWindow),
                config.shapeSigma
            )
            reasonFor(shape, reversedShape, direction, start, position)
        }
        return StrokeScore(
            total = total,
            shape = shape,
            direction = direction,
            start = start,
            end = end,
            position = position,
            turnAngle = turn,
            correct = correct,
            reason = reason,
            hint = reason?.defaultHint
        )
    }

    private fun reasonFor(
        shape: Float,
        reversedShape: Float,
        direction: Float,
        start: Float,
        position: Float
    ): FailureReason {
        if (direction < 35f && reversedShape >= 55f && reversedShape > shape) {
            return FailureReason.WRONG_DIRECTION
        }
        if (start < 40f && shape >= 50f) return FailureReason.WRONG_START
        if (position < 40f) return FailureReason.WRONG_POSITION
        return FailureReason.WRONG_SHAPE
    }

    private fun gaussian(error: Float, sigma: Float): Float {
        val z = error / sigma
        return (100f * exp(-(z * z))).coerceIn(0f, 100f)
    }

    private fun centroidDistance(a: List<Point>, b: List<Point>): Float {
        val ax = a.sumOf { it.x.toDouble() } / a.size
        val ay = a.sumOf { it.y.toDouble() } / a.size
        val bx = b.sumOf { it.x.toDouble() } / b.size
        val by = b.sumOf { it.y.toDouble() } / b.size
        return distance(Point(ax.toFloat(), ay.toFloat()), Point(bx.toFloat(), by.toFloat()))
    }

    private fun angleDifference(a: List<Point>, b: List<Point>): Float {
        val va = chord(a)
        val vb = chord(b)
        val magA = kotlin.math.hypot(va.first, va.second)
        val magB = kotlin.math.hypot(vb.first, vb.second)
        if (magA < 1e-4f || magB < 1e-4f) return 0f
        val aa = atan2(va.second, va.first)
        val ab = atan2(vb.second, vb.first)
        return abs(wrap(aa - ab))
    }

    private fun chord(points: List<Point>): Pair<Float, Float> {
        // Use a small window at both ends to stay stable for noisy strokes.
        val k = minOf(4, points.size - 1)
        if (k <= 0) return 0f to 0f
        val dx = points[points.size - 1 - k].x - points[k].x
        val dy = points[points.size - 1 - k].y - points[k].y
        return dx to dy
    }

    private fun wrap(angle: Float): Float {
        var a = angle
        while (a > Math.PI) a -= (2 * Math.PI).toFloat()
        while (a < -Math.PI) a += (2 * Math.PI).toFloat()
        return a
    }

    private fun turnProfileDifference(a: List<Point>, b: List<Point>): Float {
        val ta = turns(a)
        val tb = turns(b)
        var sum = 0f
        for (i in ta.indices) {
            val d = abs(wrap(ta[i] - tb[i]))
            sum += d
        }
        return sum / ta.size
    }

    private fun turns(points: List<Point>): FloatArray {
        val out = FloatArray(points.size - 2)
        for (i in 1 until points.size - 1) {
            val v1x = points[i].x - points[i - 1].x
            val v1y = points[i].y - points[i - 1].y
            val v2x = points[i + 1].x - points[i].x
            val v2y = points[i + 1].y - points[i].y
            out[i - 1] = atan2(v1x * v2y - v1y * v2x, v1x * v2x + v1y * v2y)
        }
        return out
    }
}
