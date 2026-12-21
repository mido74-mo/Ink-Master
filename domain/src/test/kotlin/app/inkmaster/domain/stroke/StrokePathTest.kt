package app.inkmaster.domain.stroke

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StrokePathTest {

    @Test
    fun `path in 1024 box maps to unit box`() {
        val path = StrokePath(listOf(Point(0f, 0f), Point(512f, 512f), Point(1024f, 1024f)), 1024f)
        val n = path.normalized()
        assertEquals(0f, n.points[0].x, 1e-6f)
        assertEquals(0.5f, n.points[1].x, 1e-6f)
        assertEquals(0.5f, n.points[1].y, 1e-6f)
        assertEquals(1f, n.points[2].x, 1e-6f)
        assertFalse(n.outOfRange)
        assertFalse(n.clamped)
    }

    @Test
    fun `path in 109 box maps to unit box`() {
        val path = StrokePath(listOf(Point(10f, 20f), Point(54.5f, 109f)), 109f)
        val n = path.normalized()
        assertEquals(10f / 109f, n.points[0].x, 1e-5f)
        assertEquals(0.5f, n.points[1].x, 1e-5f)
        assertEquals(1f, n.points[1].y, 1e-5f)
        assertFalse(n.outOfRange)
    }

    @Test
    fun `out of range points are clamped and flagged`() {
        val path = StrokePath(listOf(Point(-50f, 500f), Point(1100f, 512f)), 1024f)
        val n = path.normalized()
        assertEquals(0f, n.points[0].x, 0f)
        assertEquals(1f, n.points[1].x, 0f)
        assertTrue(n.outOfRange)
        assertTrue(n.clamped)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `stroke requires at least one point`() {
        Stroke(emptyList())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `stroke rejects non finite points`() {
        Stroke(listOf(Point(Float.NaN, 0.5f)))
    }

    @Test
    fun `arc length sums segments`() {
        val s = Stroke(listOf(Point(0f, 0f), Point(0.3f, 0f), Point(0.3f, 0.4f)))
        assertEquals(0.7f, s.arcLength(), 1e-5f)
    }
}
