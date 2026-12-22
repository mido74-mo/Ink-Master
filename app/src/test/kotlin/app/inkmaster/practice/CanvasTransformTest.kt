package app.inkmaster.practice

import app.inkmaster.domain.stroke.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CanvasTransformTest {

    private fun line(x0: Float, y0: Float, x1: Float, y1: Float, steps: Int = 10): List<Point> =
        (0..steps).map { i ->
            val t = i.toFloat() / steps
            Point(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t)
        }

    @Test
    fun `default calibration is the identity`() {
        val c = Calibration.DEFAULT
        assertTrue(c.isDefault)
        val p = c.correct(Point(0.3f, 0.6f))
        assertEquals(0.3f, p.x, 1e-6f)
        assertEquals(0.6f, p.y, 1e-6f)
    }

    @Test
    fun `correction applies offset and scale around the centre then clamps`() {
        val c = Calibration(offsetX = 0.1f, offsetY = -0.05f, scale = 1.2f)
        val p = c.correct(Point(0.6f, 0.4f))
        // x = (0.6 - 0.5 - 0.1) / 1.2 + 0.5 = 0.5
        assertEquals(0.5f, p.x, 1e-5f)
        // y = (0.4 - 0.5 + 0.05) / 1.2 + 0.5 = 0.458333
        assertEquals(0.458333f, p.y, 1e-4f)
        val clamped = c.correct(Point(2f, -1f))
        assertEquals(1f, clamped.x, 0f)
        assertEquals(0f, clamped.y, 0f)
    }

    @Test
    fun `calibration rejects invalid values`() {
        val bad = runCatching { Calibration(scale = 0f) }.isFailure
        assertTrue(bad)
        assertTrue(runCatching { Calibration(offsetX = Float.NaN) }.isFailure)
        assertTrue(runCatching { Calibration(offsetY = Float.POSITIVE_INFINITY) }.isFailure)
    }

    @Test
    fun `fromTrace returns default for an accurate centred cross`() {
        val strokes = listOf(
            line(0.25f, 0.5f, 0.75f, 0.5f),
            line(0.5f, 0.25f, 0.5f, 0.75f)
        )
        val c = Calibration.fromTrace(strokes)
        assertNotNull(c)
        assertEquals(Calibration.DEFAULT, c)
    }

    @Test
    fun `fromTrace measures an offset cross`() {
        val strokes = listOf(
            line(0.3f, 0.56f, 0.8f, 0.56f),
            line(0.55f, 0.31f, 0.55f, 0.81f)
        )
        val c = Calibration.fromTrace(strokes)!!
        assertEquals(0.05f, c.offsetX, 1e-4f)
        assertEquals(0.06f, c.offsetY, 1e-4f)
        assertEquals(1f, c.scale, 1e-4f)
    }

    @Test
    fun `fromTrace measures a scaled cross`() {
        val strokes = listOf(
            line(0.2f, 0.5f, 0.8f, 0.5f),
            line(0.5f, 0.2f, 0.5f, 0.8f)
        )
        val c = Calibration.fromTrace(strokes)!!
        assertEquals(0f, c.offsetX, 1e-4f)
        assertEquals(0f, c.offsetY, 1e-4f)
        assertEquals(1.2f, c.scale, 1e-4f)
    }

    @Test
    fun `fromTrace clamps extreme offset and scale`() {
        val strokes = listOf(
            line(0.3f, 0.65f, 1f, 0.65f),
            line(0.65f, 0.3f, 0.65f, 1f)
        )
        val c = Calibration.fromTrace(strokes)!!
        assertEquals(0.15f, c.offsetX, 1e-4f)
        assertEquals(0.15f, c.offsetY, 1e-4f)
        assertEquals(1.3f, c.scale, 1e-4f)
        val small = listOf(
            line(0.3f, 0.6f, 0.55f, 0.6f),
            line(0.42f, 0.45f, 0.42f, 0.7f)
        )
        assertEquals(0.75f, Calibration.fromTrace(small)!!.scale, 1e-4f)
    }

    @Test
    fun `fromTrace rejects traces that are too short or degenerate`() {
        assertNull(Calibration.fromTrace(emptyList()))
        assertNull(Calibration.fromTrace(listOf(listOf(Point(0.25f, 0.5f), Point(0.75f, 0.5f)))))
        // Enough points but tiny span.
        assertNull(Calibration.fromTrace(listOf(line(0.49f, 0.49f, 0.49f, 0.52f, steps = 20))))
        // Enough points, good span, but non-finite points are filtered out.
        val withNaN = listOf(line(0.25f, 0.5f, 0.75f, 0.5f)) + List(3) { listOf(Point(Float.NaN, 0.5f)) }
        assertNull(Calibration.fromTrace(withNaN))
    }

    @Test
    fun `canvas transform maps between pixels and unit box`() {
        val t = CanvasTransform(400f)
        val unit = t.touchToUnit(100f, 300f)
        assertEquals(0.25f, unit.x, 1e-5f)
        assertEquals(0.75f, unit.y, 1e-5f)
        val px = t.unitToPx(unit)
        assertEquals(100f, px.x, 1e-3f)
        assertEquals(300f, px.y, 1e-3f)
        assertEquals(12f, t.strokeWidth(), 1e-4f)
        assertEquals(0f, t.touchToUnit(-20f, 500f).x, 0f)
        assertEquals(1f, t.touchToUnit(-20f, 500f).y, 0f)
        assertEquals(Point(0.5f, 0.5f), t.touchToUnit(Float.NaN, Float.POSITIVE_INFINITY))
    }

    @Test
    fun `canvas transform applies calibration`() {
        val cal = Calibration(offsetX = 0.05f, offsetY = 0f, scale = 1f)
        val t = CanvasTransform(100f, cal)
        val p = t.touchToUnit(60f, 50f)
        // raw 0.6 -> (0.6 - 0.5 - 0.05) + 0.5 = 0.55
        assertEquals(0.55f, p.x, 1e-4f)
        assertEquals(0.5f, p.y, 1e-4f)
        assertFalse(t.calibration.isDefault)
    }

    @Test
    fun `canvas transform requires a positive finite size`() {
        assertTrue(runCatching { CanvasTransform(0f) }.isFailure)
        assertTrue(runCatching { CanvasTransform(Float.NaN) }.isFailure)
        assertTrue(runCatching { CanvasTransform(-10f) }.isFailure)
    }
}
