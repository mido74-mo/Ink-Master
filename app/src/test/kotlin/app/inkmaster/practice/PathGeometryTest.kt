package app.inkmaster.practice

import app.inkmaster.domain.stroke.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PathGeometryTest {
    private val line = listOf(Point(0f, 0f), Point(1f, 0f))

    @Test
    fun zeroOrNegativeFractionIsEmpty() {
        assertTrue(PathGeometry.partialPolyline(line, 0f).isEmpty())
        assertTrue(PathGeometry.partialPolyline(line, -0.5f).isEmpty())
    }

    @Test
    fun fullFractionReturnsWholePolyline() {
        assertEquals(line, PathGeometry.partialPolyline(line, 1f))
        assertEquals(line, PathGeometry.partialPolyline(line, 2f))
    }

    @Test
    fun halfFractionStopsHalfwayAlongStraightLine() {
        val half = PathGeometry.partialPolyline(line, 0.5f)
        assertEquals(2, half.size)
        assertTrue(abs(half.last().x - 0.5f) < 1e-4f)
        assertTrue(abs(half.last().y) < 1e-4f)
    }

    @Test
    fun fractionUsesArcLengthAcrossBends() {
        val bent = listOf(Point(0f, 0f), Point(0.5f, 0f), Point(0.5f, 0.5f))
        val quarter = PathGeometry.partialPolyline(bent, 0.25f)
        assertTrue(abs(quarter.last().x - 0.25f) < 1e-4f)
        assertTrue(abs(quarter.last().y) < 1e-4f)
        val threeQuarters = PathGeometry.partialPolyline(bent, 0.75f)
        assertEquals(3, threeQuarters.size)
        assertTrue(abs(threeQuarters.last().x - 0.5f) < 1e-4f)
        assertTrue(abs(threeQuarters.last().y - 0.25f) < 1e-4f)
    }

    @Test
    fun lengthSumsSegments() {
        assertEquals(1f, PathGeometry.length(line), 1e-4f)
        val bent = listOf(Point(0f, 0f), Point(0.3f, 0.4f))
        assertEquals(0.5f, PathGeometry.length(bent), 1e-4f)
        assertEquals(0f, PathGeometry.length(emptyList()), 1e-4f)
    }

    @Test
    fun singlePointPolylineIsReturnedWhole() {
        val point = listOf(Point(0.2f, 0.3f))
        assertEquals(point, PathGeometry.partialPolyline(point, 0.4f))
    }
}
