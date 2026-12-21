package app.inkmaster.domain.scoring

import app.inkmaster.domain.Fixtures
import app.inkmaster.domain.stroke.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DtwTest {

    private val line = Fixtures.horizontal()

    @Test
    fun `identical paths give zero`() {
        assertEquals(0f, Dtw.distance(line, line, 4), 1e-6f)
    }

    @Test
    fun `reversed path gives high distance`() {
        val d = Dtw.distance(line, line.reversed(), 4)
        assertTrue("expected large distance, got $d", d > 0.1f)
        assertTrue(d > 2f * Dtw.distance(line, Fixtures.shifted(line, 0f, 0.05f), 4))
    }

    @Test
    fun `parallel offset distance is proportional`() {
        val near = Dtw.distance(line, Fixtures.shifted(line, 0f, 0.05f), 32)
        val far = Dtw.distance(line, Fixtures.shifted(line, 0f, 0.10f), 32)
        assertTrue(near > 0f)
        assertEquals(2f, far / near, 0.05f)
    }

    @Test
    fun `window zero restricts warping`() {
        // Constant offset still matches diagonally even with window 0.
        val d = Dtw.distance(line, Fixtures.shifted(line, 0f, 0.1f), 0)
        assertTrue(d > 0f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `empty sequence is rejected`() {
        Dtw.distance(emptyList(), line, 4)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `non finite point is rejected`() {
        Dtw.distance(listOf(Point(Float.NaN, 0f)), listOf(Point(0f, 0f)), 4)
    }

    @Test
    fun `wobble stays close`() {
        val d = Dtw.distance(line, Fixtures.noisy(line, 0.004f), 4)
        assertTrue("expected small distance, got $d", d < 0.02f)
    }
}
