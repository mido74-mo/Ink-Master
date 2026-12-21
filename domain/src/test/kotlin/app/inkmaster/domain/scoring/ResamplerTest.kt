package app.inkmaster.domain.scoring

import app.inkmaster.domain.stroke.Point
import app.inkmaster.domain.stroke.distance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResamplerTest {

    @Test
    fun `two points become 32 evenly spaced points`() {
        val out = Resampler.resample(listOf(Point(0f, 0f), Point(1f, 0f)), 32)
        assertEquals(32, out.size)
        assertEquals(0f, out.first().x, 1e-6f)
        assertEquals(1f, out.last().x, 1e-6f)
        val step = 1f / 31f
        for (i in out.indices) {
            assertEquals(i * step, out[i].x, 1e-4f)
        }
    }

    @Test
    fun `duplicate points do not divide by zero`() {
        val out = Resampler.resample(listOf(Point(0.5f, 0.5f), Point(0.5f, 0.5f), Point(0.7f, 0.5f)), 32)
        assertEquals(32, out.size)
        assertTrue(out.all { it.x.isFinite() && it.y.isFinite() })
        assertEquals(0.7f, out.last().x, 1e-5f)
    }

    @Test
    fun `all identical points return copies of that point`() {
        val p = Point(0.25f, 0.75f)
        val out = Resampler.resample(listOf(p, p, p), 32)
        assertEquals(32, out.size)
        assertTrue(out.all { it == p })
    }

    @Test
    fun `single point returns 32 copies`() {
        val p = Point(0.1f, 0.2f)
        val out = Resampler.resample(listOf(p), 32)
        assertEquals(32, out.size)
        assertTrue(out.all { it == p })
    }

    @Test
    fun `arc length spacing is uniform within 1e-3 on a smooth path`() {
        // A dense circular arc: consecutive resampled points must be equally spaced.
        val input = (0..100).map { i ->
            val a = i.toFloat() / 100f * (Math.PI.toFloat() / 2f)
            Point(0.5f + 0.3f * kotlin.math.cos(a), 0.5f + 0.3f * kotlin.math.sin(a))
        }
        val out = Resampler.resample(input, 32)
        val segments = (1 until out.size).map { distance(out[it - 1], out[it]) }
        val expected = segments.sum() / segments.size
        for (s in segments) {
            assertEquals(expected, s, 1e-3f)
        }
    }

    @Test
    fun `samples straddling a corner are still equally spaced along the path`() {
        val input = listOf(Point(0f, 0f), Point(0.5f, 0f), Point(0.5f, 0.5f))
        val out = Resampler.resample(input, 32)
        // Sample 15 lands at x=0.5 (the corner) and sample 16 after it; the path
        // length from sample 15 to 16 equals the uniform step.
        val step = 1.0f / 31f
        assertEquals(15f * step, out[15].x, 1e-4f)
        assertEquals(0f, out[15].y, 1e-4f)
        assertEquals(0.5f, out[16].x, 1e-4f)
        assertEquals(16f * step - 0.5f, out[16].y, 1e-4f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `non finite point is rejected`() {
        Resampler.resample(listOf(Point(Float.NaN, 0f), Point(1f, 0f)), 32)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `count below two is rejected`() {
        Resampler.resample(listOf(Point(0f, 0f), Point(1f, 0f)), 1)
    }
}
