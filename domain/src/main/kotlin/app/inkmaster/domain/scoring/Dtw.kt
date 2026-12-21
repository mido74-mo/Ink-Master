package app.inkmaster.domain.scoring

import app.inkmaster.domain.stroke.Point
import app.inkmaster.domain.stroke.distance
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

object Dtw {
    /**
     * Sakoe-Chiba banded dynamic time warping distance between two point sequences.
     * The accumulated cost is scaled by (n + m) so results stay comparable across
     * sequence lengths; identical sequences give 0 and a constant offset of d gives
     * roughly 0.48 * d for 32-point inputs.
     */
    fun distance(a: List<Point>, b: List<Point>, window: Int = 4): Float {
        require(a.isNotEmpty() && b.isNotEmpty()) { "DTW needs two non-empty sequences" }
        require(a.all { it.isFinite() } && b.all { it.isFinite() }) { "DTW received a non-finite point" }
        val n = a.size
        val m = b.size
        val band = max(window, abs(n - m))
        val inf = Float.MAX_VALUE / 4f
        var prev = FloatArray(m + 1) { inf }
        var cur = FloatArray(m + 1) { inf }
        prev[0] = 0f
        for (i in 1..n) {
            cur.fill(inf)
            val from = max(1, i - band)
            val to = min(m, i + band)
            for (j in from..to) {
                val cost = distance(a[i - 1], b[j - 1])
                cur[j] = cost + minOf(prev[j], cur[j - 1], prev[j - 1])
            }
            val tmp = prev
            prev = cur
            cur = tmp
        }
        return prev[m] / (n + m)
    }
}
